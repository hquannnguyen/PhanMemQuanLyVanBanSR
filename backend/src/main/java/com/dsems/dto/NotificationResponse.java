package com.dsems.dto;

import com.dsems.entity.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
    private Long id;
    private Long documentId;
    private String documentCode;
    private String documentTitle;
    private NotificationType type;
    private String milestone;
    private String message;
    private String status;
    private boolean isRead;
    private LocalDateTime sentAt;
}

