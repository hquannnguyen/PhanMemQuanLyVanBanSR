package com.dsems.service.impl;

import com.dsems.entity.*;
import com.dsems.enums.NotificationType;
import com.dsems.enums.NotificationMilestone;
import com.dsems.enums.NotificationStatus;
import com.dsems.exception.ExceptionMessages;
import com.dsems.exception.NotFoundException;
import com.dsems.repository.NotificationRepository;
import com.dsems.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final JavaMailSender mailSender;
    private final com.dsems.service.AlertConfigService alertConfigService;

    @Value("${app.mail.from:noreply@dsems.local}")
    private String fromEmail;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   JavaMailSender mailSender,
                                   @org.springframework.context.annotation.Lazy com.dsems.service.AlertConfigService alertConfigService) {
        this.notificationRepository = notificationRepository;
        this.mailSender = mailSender;
        this.alertConfigService = alertConfigService;
    }

    @Override
    @Transactional
    public Notification createNotification(User user, Document doc, NotificationType type, NotificationMilestone milestone, String message) {
        // Kiểm tra tránh trùng lặp
        boolean isContinuous = alertConfigService.isContinuousNotifyEnabled(doc);

        if (!isContinuous && milestone != null) {
            if (notificationRepository.existsByDocumentIdAndUserIdAndMilestone(doc.getId(), user.getId(), milestone)) {
                log.debug("Thông báo milestone {} đã tồn tại cho văn bản ID: {}, user ID: {}", milestone, doc.getId(), user.getId());
                return null;
            }
        }

        Notification notification = Notification.builder()
                .user(user)
                .document(doc)
                .type(type)
                .milestone(isContinuous ? null : milestone)
                .message(message)
                .status(NotificationStatus.PENDING)
                .sentAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .build();

        return notificationRepository.save(notification);
    }

    @Override
    public java.util.Optional<Notification> getLastNotification(Long documentId, Long userId, NotificationType type) {
        return notificationRepository.findFirstByDocumentIdAndUserIdAndTypeOrderBySentAtDesc(documentId, userId, type);
    }

    @Override
    @Async
    public void sendEmailNotification(Long notificationId, String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            
            // Cập nhật trạng thái gửi thành công
            updateNotificationStatus(notificationId, NotificationStatus.SENT);
            log.info("Đã gửi email cảnh báo thành công tới {}", to);
        } catch (Exception e) {
            // Cập nhật trạng thái gửi thất bại để có thể retry sau này
            updateNotificationStatus(notificationId, NotificationStatus.FAILED);
            log.error("Lỗi khi gửi email cảnh báo tới {}: {}", to, e.getMessage());
        }
    }

    @Override
    @Transactional
    public void updateNotificationStatus(Long notificationId, NotificationStatus status) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setStatus(status);
            if (status == NotificationStatus.SENT) {
                n.setSentAt(LocalDateTime.now());
            }
            notificationRepository.save(n);
        });
    }

    @Override
    public List<Notification> getNotificationsForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.NOTIFICATION_NOT_FOUND, notificationId)));
        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().filter(n -> n.getStatus() != NotificationStatus.READ).toList();
        for (Notification n : unread) {
            n.setStatus(NotificationStatus.READ);
            n.setReadAt(LocalDateTime.now());
        }
        notificationRepository.saveAll(unread);
    }

    @Override
    @Transactional
    public void deleteNotification(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.NOTIFICATION_NOT_FOUND, notificationId)));
        
        if (!notification.getUser().getId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Bạn không có quyền xóa thông báo này");
        }
        
        notificationRepository.delete(notification);
    }

    @Override
    @Transactional
    public void deleteAllNotifications(Long userId) {
        List<Notification> userNotifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        notificationRepository.deleteAll(userNotifications);
    }
}
