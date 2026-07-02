package com.dsems.service;

import com.dsems.entity.Document;
import com.dsems.entity.Notification;
import com.dsems.entity.User;
import com.dsems.enums.NotificationMilestone;
import com.dsems.enums.NotificationStatus;
import com.dsems.enums.NotificationType;

import java.util.List;

public interface NotificationService {
    Notification createNotification(User user, Document doc, NotificationType type, NotificationMilestone milestone, String message);
    void sendEmailNotification(Long notificationId, String to, String subject, String body);
    List<Notification> getNotificationsForUser(Long userId);
    void markAsRead(Long notificationId);
    void markAllAsRead(Long userId);
    java.util.Optional<Notification> getLastNotification(Long documentId, Long userId, NotificationType type);
    void updateNotificationStatus(Long notificationId, NotificationStatus status);
    void deleteNotification(Long notificationId, Long userId);
    void deleteAllNotifications(Long userId);
}

