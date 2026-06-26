package com.dsems.service.impl;

import com.dsems.entity.Document;
import com.dsems.entity.DocumentStatus;
import com.dsems.entity.Notification;
import com.dsems.entity.NotificationType;
import com.dsems.entity.User;
import com.dsems.repository.DocumentRepository;
import com.dsems.service.AlertConfigService;
import com.dsems.service.DocumentService;
import com.dsems.service.NotificationService;
import com.dsems.service.SchedulerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
public class SchedulerServiceImpl implements SchedulerService {

    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final AlertConfigService alertConfigService;
    private final NotificationService notificationService;

    @Value("#{'${app.notification.milestones:30,15,7,1}'.split(',')}")
    private List<Integer> milestones;

    @Value("${app.mail.app-url:http://localhost:80}")
    private String appUrl;

    public SchedulerServiceImpl(DocumentRepository documentRepository,
                                DocumentService documentService,
                                AlertConfigService alertConfigService,
                                NotificationService notificationService) {
        this.documentRepository = documentRepository;
        this.documentService = documentService;
        this.alertConfigService = alertConfigService;
        this.notificationService = notificationService;
    }

    @Override
    @Scheduled(cron = "${scheduler.update-status-cron:0 1 0 * * ?}")
    @Transactional
    public void updateAllDocumentStatuses() {
        log.info("Bắt đầu Job 1: Cập nhật trạng thái toàn bộ văn bản");
        List<Document> docs = documentRepository.findByIsDeletedFalse();
        int updatedCount = 0;

        for (Document doc : docs) {
            DocumentStatus oldStatus = doc.getStatus();
            DocumentStatus newStatus = documentService.calculateStatus(doc);
            if (oldStatus != newStatus) {
                doc.setStatus(newStatus);
                documentRepository.save(doc);
                updatedCount++;
                log.info("Cập nhật trạng thái văn bản code: {} từ {} sang {}", doc.getCode(), oldStatus, newStatus);
            }
        }
        log.info("Hoàn thành Job 1: Đã cập nhật {} văn bản", updatedCount);
    }

    @Override
    @Scheduled(cron = "${scheduler.check-expiry-cron:0 */5 * * * ?}")
    @Transactional
    public void checkExpiringDocuments() {
        log.info("Bắt đầu Job 2: Kiểm tra cảnh báo hết hạn văn bản");
        List<Document> docs = documentRepository.findByIsDeletedFalse();
        for (Document doc : docs) {
            try {
                processNotificationMilestone(doc);
            } catch (Exception e) {
                log.error("Lỗi khi xử lý cảnh báo cho văn bản ID {}: {}", doc.getId(), e.getMessage());
            }
        }
        log.info("Hoàn thành Job 2: Kiểm tra cảnh báo hết hạn văn bản");
    }

    @Override
    @Transactional
    public void processNotificationMilestone(Document doc) {
        if (doc.getExpirationDate() == null) {
            return;
        }

        DocumentStatus status = documentService.calculateStatus(doc);
        long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), doc.getExpirationDate());

        NotificationType type;
        int alertDayValue;
        boolean isContinuous = alertConfigService.isContinuousNotifyEnabled(doc);

        if (status == DocumentStatus.EXPIRED) {
            type = NotificationType.EXPIRED;
            alertDayValue = 0;
        } else if (status == DocumentStatus.EXPIRING) {
            if (isContinuous || milestones.contains((int) daysLeft)) {
                type = NotificationType.EXPIRING;
                alertDayValue = (int) daysLeft;
            } else {
                return;
            }
        } else {
            return;
        }

        // Người nhận thông báo
        User recipient = doc.getResponsibleUser();
        if (recipient == null) {
            recipient = doc.getCreatedBy();
        }

        if (recipient == null || !recipient.isEnabled()) {
            return;
        }

        // Nếu bật thông báo liên tục, kiểm tra khoảng thời gian gửi
        if (isContinuous) {
            if (!shouldSendContinuousNotification(doc, recipient, type)) {
                return;
            }
        }

        String message;
        String subject;
        if (type == NotificationType.EXPIRED) {
            subject = "[DSEMS] Cảnh báo: Văn bản/SR đã hết hạn - " + doc.getCode();
            message = "Văn bản/SR [" + doc.getCode() + "] - " + doc.getTitle() + " đã hết hạn sử dụng.";
        } else {
            subject = "[DSEMS] Cảnh báo: Văn bản/SR sắp hết hạn - " + doc.getCode();
            message = "Văn bản/SR [" + doc.getCode() + "] - " + doc.getTitle() + " sắp hết hạn trong " + daysLeft + " ngày.";
        }

        // Tạo thông báo trong ứng dụng (tự động chống trùng lặp tại repo/service)
        Notification notification = notificationService.createNotification(recipient, doc, type, alertDayValue, message);
        
        // Nếu thông báo mới được tạo thành công (không trùng lặp) và email được bật, tiến hành gửi email
        if (notification != null) {
            boolean isEmailEnabled = alertConfigService.isEmailNotifyEnabled(doc);
            if (isEmailEnabled && recipient.getEmail() != null) {
                String emailBody = message + "\n\nXem chi tiết văn bản tại: " + appUrl + "/documents/" + doc.getId();
                notificationService.sendEmailNotification(recipient.getEmail(), subject, emailBody);
            }
        }
    }

    private boolean shouldSendContinuousNotification(Document doc, User recipient, NotificationType type) {
        java.util.Optional<Notification> lastNotifOpt = notificationService.getLastNotification(doc.getId(), recipient.getId(), type);
        
        if (lastNotifOpt.isEmpty()) {
            return true;
        }

        Notification lastNotif = lastNotifOpt.get();
        String intervalStr = alertConfigService.getEffectiveNotifyInterval(doc);
        java.time.LocalDateTime lastSent = lastNotif.getSentAt();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();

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

        long minutesSinceLastSent = java.time.Duration.between(lastSent, now).toMinutes();
        return minutesSinceLastSent >= durationMinutes;
    }
}
