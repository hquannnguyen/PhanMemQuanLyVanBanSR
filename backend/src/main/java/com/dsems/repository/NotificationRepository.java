package com.dsems.repository;

import com.dsems.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByDocumentIdAndUserIdAndAlertDay(Long documentId, Long userId, Integer alertDay);

    boolean existsByDocumentIdAndUserIdAndType(Long documentId, Long userId, com.dsems.entity.NotificationType type);

    java.util.Optional<Notification> findFirstByDocumentIdAndUserIdAndTypeOrderBySentAtDesc(Long documentId, Long userId, com.dsems.entity.NotificationType type);

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
}
