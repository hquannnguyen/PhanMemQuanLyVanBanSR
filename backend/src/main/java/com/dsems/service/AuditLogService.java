package com.dsems.service;

import com.dsems.dto.AuditLogResponse;
import com.dsems.entity.User;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import com.dsems.enums.AuditStatus;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;

public interface AuditLogService {
    void logAction(String username, AuditAction action, AuditModule module, Long entityId, 
                   JsonNode oldValue, JsonNode newValue, AuditStatus status, String description, String errorMessage);
                   
    void logAction(User user, AuditAction action, AuditModule module, Long entityId, 
                   JsonNode oldValue, JsonNode newValue, AuditStatus status, String description, String errorMessage);

    Page<AuditLogResponse> searchLogs(String username, AuditModule module, AuditAction action, 
                                      AuditStatus status, LocalDateTime fromDate, LocalDateTime toDate, Pageable pageable);
}
