package com.dsems.service;

import com.dsems.entity.Document;
import com.dsems.entity.Notification;
import com.dsems.entity.NotificationType;
import com.dsems.entity.User;

import java.util.List;

public interface NotificationService {
    Notification createNotification(User user, Document doc, NotificationType type, Integer alertDay, String message);
    void sendEmailNotification(String to, String subject, String body);
    List<Notification> getNotificationsForUser(Long userId);
    void markAsRead(Long notificationId);
    void markAllAsRead(Long userId);
    java.util.Optional<Notification> getLastNotification(Long documentId, Long userId, NotificationType type);
}
