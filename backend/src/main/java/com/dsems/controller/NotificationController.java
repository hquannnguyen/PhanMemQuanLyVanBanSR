package com.dsems.controller;

import com.dsems.dto.ApiResponse;
import com.dsems.dto.NotificationResponse;
import com.dsems.entity.Notification;
import com.dsems.entity.User;
import com.dsems.repository.UserRepository;
import com.dsems.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import com.dsems.config.EndpointConfig;
import com.dsems.enums.NotificationStatus;
import com.dsems.enums.NotificationType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(EndpointConfig.NOTIFICATIONS_BASE)
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final com.dsems.service.SchedulerService schedulerService;

    public NotificationController(NotificationService notificationService, UserRepository userRepository, com.dsems.service.SchedulerService schedulerService) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.schedulerService = schedulerService;
    }

    @PostMapping("/trigger-scheduler")
    public ResponseEntity<ApiResponse<Void>> triggerScheduler() {
        schedulerService.updateAllDocumentStatuses();
        schedulerService.checkExpiringDocuments();
        return ResponseEntity.ok(ApiResponse.success(null, "Kích hoạt kiểm tra cảnh báo thành công"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getMyNotifications() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);
        if (currentUser == null) {
            return ResponseEntity.status(401).build();
        }

        List<Notification> notifications = notificationService.getNotificationsForUser(currentUser.getId());
        List<NotificationResponse> responseList = notifications.stream()
                .map(n -> NotificationResponse.builder()
                        .id(n.getId())
                        .documentId(n.getDocument().getId())
                        .documentCode(n.getDocument().getCode())
                        .documentTitle(n.getDocument().getTitle())
                        .type(n.getType())
                        .milestone(n.getMilestone() != null ? n.getMilestone().getValue() : null)
                        .message(n.getMessage())
                        .status(n.getStatus().name())
                        .isRead(n.getStatus() == NotificationStatus.READ)
                        .sentAt(n.getSentAt())
                        .build())
                .toList();

        return ResponseEntity.ok(ApiResponse.success(responseList, "Lấy danh sách thông báo thành công"));

    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Đánh dấu đã đọc thông báo thành công"));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElse(null);
        if (currentUser == null) {
            return ResponseEntity.status(401).build();
        }
        notificationService.markAllAsRead(currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success(null, "Đánh dấu tất cả thông báo đã đọc thành công"));
    }
}
