package com.dsems.service.impl;

import com.dsems.entity.Document;
import com.dsems.entity.Notification;
import com.dsems.entity.NotificationType;
import com.dsems.entity.User;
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
    public Notification createNotification(User user, Document doc, NotificationType type, Integer alertDay, String message) {
        // Kiểm tra tránh trùng lặp
        boolean isContinuous = alertConfigService.isContinuousNotifyEnabled(doc);

        if (!isContinuous) {
            if (type == NotificationType.EXPIRED) {
                if (notificationRepository.existsByDocumentIdAndUserIdAndType(doc.getId(), user.getId(), type)) {
                    log.debug("Thông báo EXPIRED đã tồn tại cho văn bản ID: {}, user ID: {}", doc.getId(), user.getId());
                    return null;
                }
            } else {
                if (alertDay != null && notificationRepository.existsByDocumentIdAndUserIdAndAlertDay(doc.getId(), user.getId(), alertDay)) {
                    log.debug("Thông báo đã tồn tại cho văn bản ID: {}, user ID: {}, alertDay: {}", doc.getId(), user.getId(), alertDay);
                    return null;
                }
            }
        }

        Notification notification = Notification.builder()
                .user(user)
                .document(doc)
                .type(type)
                .alertDay(isContinuous ? null : alertDay)
                .message(message)
                .isRead(false)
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
    public void sendEmailNotification(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Đã gửi email cảnh báo thành công tới {}", to);
        } catch (Exception e) {
            log.error("Lỗi khi gửi email cảnh báo tới {}: {}", to, e.getMessage());
        }
    }

    @Override
    public List<Notification> getNotificationsForUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    @Transactional
    public void markAsRead(Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo với ID: " + notificationId));
        notification.setRead(true);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().filter(n -> !n.isRead()).toList();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(LocalDateTime.now());
        }
        notificationRepository.saveAll(unread);
    }
}
