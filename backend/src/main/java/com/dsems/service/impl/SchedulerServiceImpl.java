package com.dsems.service.impl;

import com.dsems.entity.*;
import com.dsems.enums.DocumentStatus;
import com.dsems.enums.NotificationType;
import com.dsems.enums.NotificationMilestone;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import com.dsems.enums.AuditStatus;
import com.dsems.repository.DocumentRepository;
import com.dsems.service.AlertConfigService;
import com.dsems.service.DocumentService;
import com.dsems.service.NotificationService;
import com.dsems.service.SchedulerService;
import com.dsems.service.AuditLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
public class SchedulerServiceImpl implements SchedulerService {

    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final AlertConfigService alertConfigService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    @Value("${app.mail.app-url:http://localhost:80}")
    private String appUrl;

    public SchedulerServiceImpl(DocumentRepository documentRepository,
                                DocumentService documentService,
                                AlertConfigService alertConfigService,
                                NotificationService notificationService,
                                AuditLogService auditLogService) {
        this.documentRepository = documentRepository;
        this.documentService = documentService;
        this.alertConfigService = alertConfigService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Scheduled(cron = "${scheduler.update-status-cron:0 1 0 * * ?}")
    @Transactional
    public void updateAllDocumentStatuses() {
        log.info("Bắt đầu Job 1: Cập nhật trạng thái toàn bộ văn bản");
        int updatedCount = 0;
        try {
            List<Document> docs = documentRepository.findByIsDeletedFalse();
            for (Document doc : docs) {
                DocumentStatus oldStatus = doc.getStatus();
                DocumentStatus newStatus = documentService.calculateStatus(doc);
                if (oldStatus != newStatus) {
                    doc.setStatus(newStatus);
                    documentRepository.save(doc);
                    updatedCount++;
                    log.info("Cập nhật trạng thái văn bản code: {} từ {} sang {}", doc.getCode(), oldStatus, newStatus);
                    
                    if (newStatus == DocumentStatus.EXPIRED) {
                        try {
                            sendExpiredNotification(doc);
                        } catch (Exception e) {
                            log.error("Lỗi khi gửi thông báo hết hạn cho văn bản {}: {}", doc.getCode(), e.getMessage());
                        }
                    }
                }
            }
            log.info("Hoàn thành Job 1: Đã cập nhật {} văn bản", updatedCount);
            
            auditLogService.logAction(
                "SYSTEM",
                AuditAction.UPDATE,
                AuditModule.SYSTEM,
                null,
                null,
                null,
                AuditStatus.SUCCESS,
                "Tác vụ quét ngầm cập nhật trạng thái văn bản hết hạn. Đã cập nhật " + updatedCount + " văn bản.",
                null
            );
        } catch (Exception ex) {
            log.error("Lỗi khi chạy Job 1: {}", ex.getMessage());
            auditLogService.logAction(
                "SYSTEM",
                AuditAction.UPDATE,
                AuditModule.SYSTEM,
                null,
                null,
                null,
                AuditStatus.FAILED,
                "Tác vụ quét ngầm cập nhật trạng thái văn bản hết hạn thất bại",
                ex.getMessage()
            );
            throw ex;
        }
    }

    @Override
    @Scheduled(cron = "${scheduler.check-expiry-cron:0 0 * * * ?}")
    @Transactional
    public void checkExpiringDocuments() {
        log.info("Bắt đầu Job 2: Kiểm tra cảnh báo hết hạn văn bản");
        int checkedCount = 0;
        try {
            List<Document> docs = documentRepository.findActiveDocumentsNeedingAlertCheck(LocalDate.now().plusDays(90));
            for (Document doc : docs) {
                try {
                    processNotificationMilestone(doc);
                    checkedCount++;
                } catch (Exception e) {
                    log.error("Lỗi khi xử lý cảnh báo cho văn bản ID {}: {}", doc.getId(), e.getMessage());
                }
            }
            log.info("Hoàn thành Job 2: Kiểm tra cảnh báo hết hạn văn bản");
            
            auditLogService.logAction(
                "SYSTEM",
                AuditAction.UPDATE,
                AuditModule.SYSTEM,
                null,
                null,
                null,
                AuditStatus.SUCCESS,
                "Tác vụ quét ngầm kiểm tra cảnh báo hết hạn văn bản thành công. Đã kiểm tra " + checkedCount + " văn bản.",
                null
            );
        } catch (Exception ex) {
            log.error("Lỗi khi chạy Job 2: {}", ex.getMessage());
            auditLogService.logAction(
                "SYSTEM",
                AuditAction.UPDATE,
                AuditModule.SYSTEM,
                null,
                null,
                null,
                AuditStatus.FAILED,
                "Tác vụ quét ngầm kiểm tra cảnh báo hết hạn văn bản thất bại",
                ex.getMessage()
            );
            throw ex;
        }
    }

    @Override
    @Transactional
    public void processNotificationMilestone(Document doc) {
        if (doc.getExpirationDate() == null || doc.getStatus() != DocumentStatus.ACTIVE) {
            return;
        }

        List<AlertMilestone> milestones = alertConfigService.getEffectiveMilestones(doc);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiryDateTime = doc.getExpirationDate().plusDays(1).atStartOfDay();

        long hoursLeft = ChronoUnit.HOURS.between(now, expiryDateTime);
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), doc.getExpirationDate());

        for (AlertMilestone milestone : milestones) {
            long milestoneHours = milestone.getUnit().equalsIgnoreCase("DAY") ? milestone.getValue() * 24L : milestone.getValue();
            long tolerance = milestone.getUnit().equalsIgnoreCase("DAY") ? 24L : 2L;

            if (hoursLeft <= milestoneHours && hoursLeft > (milestoneHours - tolerance)) {
                String milestoneKey = milestone.getValue() + milestone.getUnit().substring(0, 1).toUpperCase();
                NotificationMilestone milestoneEnum = NotificationMilestone.fromValue(milestoneKey);
                
                if (milestoneEnum != null) {
                    User recipient = getRecipient(doc);
                    if (recipient == null || !recipient.isEnabled()) {
                        continue;
                    }

                    String subject = "[DSEMS] Cảnh báo: Văn bản/SR sắp hết hạn - " + doc.getCode();
                    String message = "Văn bản/SR [" + doc.getCode() + "] - " + doc.getTitle() + " sắp hết hạn trong " + 
                                     (milestone.getUnit().equalsIgnoreCase("DAY") ? milestone.getValue() + " ngày" : milestone.getValue() + " giờ") + ".";

                    Notification notification = notificationService.createNotification(recipient, doc, NotificationType.EXPIRING, milestoneEnum, message);
                    if (notification != null) {
                        sendEmailIfEnabled(doc, recipient, notification.getId(), subject, message);
                    }
                }
            }
        }

        boolean isContinuous = alertConfigService.isContinuousNotifyEnabled(doc);
        int alertDays = alertConfigService.getEffectiveAlertDays(doc);
        if (isContinuous && hoursLeft <= alertDays * 24L) {
            User recipient = getRecipient(doc);
            if (recipient != null && recipient.isEnabled() && shouldSendContinuousNotification(doc, recipient, NotificationType.EXPIRING)) {
                String subject = "[DSEMS] Cảnh báo: Văn bản/SR sắp hết hạn - " + doc.getCode();
                String message = "Văn bản/SR [" + doc.getCode() + "] - " + doc.getTitle() + " sắp hết hạn trong " + daysLeft + " ngày.";

                Notification notification = notificationService.createNotification(recipient, doc, NotificationType.EXPIRING, null, message);
                if (notification != null) {
                    sendEmailIfEnabled(doc, recipient, notification.getId(), subject, message);
                }
            }
        }
    }

    private User getRecipient(Document doc) {
        User recipient = doc.getResponsibleUser();
        if (recipient == null) {
            recipient = doc.getCreatedBy();
        }
        return recipient;
    }

    private void sendEmailIfEnabled(Document doc, User recipient, Long notificationId, String subject, String message) {
        boolean isEmailEnabled = alertConfigService.isEmailNotifyEnabled(doc);
        if (isEmailEnabled && recipient.getEmail() != null) {
            String emailBody = message + "\n\nXem chi tiết văn bản tại: " + appUrl + "/documents/" + doc.getId();
            notificationService.sendEmailNotification(notificationId, recipient.getEmail(), subject, emailBody);
        }
    }

    private void sendExpiredNotification(Document doc) {
        User recipient = getRecipient(doc);
        if (recipient == null || !recipient.isEnabled()) {
            return;
        }

        String subject = "[DSEMS] Cảnh báo: Văn bản/SR đã hết hạn - " + doc.getCode();
        String message = "Văn bản/SR [" + doc.getCode() + "] - " + doc.getTitle() + " đã hết hạn sử dụng.";

        Notification notification = notificationService.createNotification(recipient, doc, NotificationType.EXPIRED, NotificationMilestone.EXPIRED, message);
        if (notification != null) {
            sendEmailIfEnabled(doc, recipient, notification.getId(), subject, message);
        }
    }

    private boolean shouldSendContinuousNotification(Document doc, User recipient, NotificationType type) {
        java.util.Optional<Notification> lastNotifOpt = notificationService.getLastNotification(doc.getId(), recipient.getId(), type);
        
        if (lastNotifOpt.isEmpty()) {
            return true;
        }

        Notification lastNotif = lastNotifOpt.get();
        String intervalStr = alertConfigService.getEffectiveNotifyInterval(doc);
        LocalDateTime lastSent = lastNotif.getSentAt();
        LocalDateTime now = LocalDateTime.now();

        if (intervalStr == null) {
            intervalStr = "1d";
        }

        long durationMinutes;
        switch (intervalStr.toLowerCase()) {
            case "30m":
            case "30_minutes":
                durationMinutes = 30;
                break;
            case "1h":
            case "1_hour":
                durationMinutes = 60;
                break;
            case "2h":
            case "2_hours":
                durationMinutes = 120;
                break;
            case "12h":
            case "12_hours":
                durationMinutes = 720;
                break;
            case "1d":
            case "daily":
            default:
                durationMinutes = 1440; // 24 hours
                break;
        }

        long minutesSinceLastSent = ChronoUnit.MINUTES.between(lastSent, now);
        return minutesSinceLastSent >= durationMinutes;
    }
}
