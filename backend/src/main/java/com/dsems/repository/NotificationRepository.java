package com.dsems.repository;

import com.dsems.entity.Notification;
import com.dsems.enums.NotificationMilestone;
import com.dsems.enums.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByDocumentIdAndUserIdAndMilestone(Long documentId, Long userId, NotificationMilestone milestone);

    boolean existsByDocumentIdAndUserIdAndType(Long documentId, Long userId, NotificationType type);

    java.util.Optional<Notification> findFirstByDocumentIdAndUserIdAndTypeOrderBySentAtDesc(Long documentId, Long userId, NotificationType type);

    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
}

