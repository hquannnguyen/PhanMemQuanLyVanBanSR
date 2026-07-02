package com.dsems.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AuditLogResponse {
    private Long id;
    private String username;
    private String action;
    private String module;
    private Long entityId;
    private JsonNode oldValue;
    private JsonNode newValue;
    private String ipAddress;
    private String userAgent;
    private String requestMethod;
    private String requestUri;
    private String status;
    private String description;
    private String errorMessage;
    private LocalDateTime createdAt;
}
