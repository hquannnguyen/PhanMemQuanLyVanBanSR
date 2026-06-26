package com.dsems.service;

import com.dsems.dto.AuditLogResponse;
import com.dsems.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {
    void logAction(String username, String action, String entityType, Long entityId, Object oldValue, Object newValue);
    void logAction(User user, String action, String entityType, Long entityId, Object oldValue, Object newValue);
    Page<AuditLogResponse> getAllLogs(Pageable pageable);
}
