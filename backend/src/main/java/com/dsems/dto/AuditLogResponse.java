package com.dsems.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AuditLogResponse {
    private Long id;
    private String username;
    private String action;
    private String entityType;
    private Long entityId;
    private Object oldValue;
    private Object newValue;
    private String ipAddress;
    private String userAgent;
    private String requestMethod;
    private String requestUri;
    private LocalDateTime createdAt;
}
