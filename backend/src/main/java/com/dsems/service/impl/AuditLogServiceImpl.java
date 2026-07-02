package com.dsems.service.impl;

import com.dsems.dto.AuditLogResponse;
import com.dsems.entity.AuditLog;
import com.dsems.entity.User;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import com.dsems.enums.AuditStatus;
import com.dsems.repository.AuditLogRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.AuditLogService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.time.LocalDateTime;

@Service
@Slf4j
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository, UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void logAction(String username, AuditAction action, AuditModule module, Long entityId, 
                           JsonNode oldValue, JsonNode newValue, AuditStatus status, String description, String errorMessage) {
        User user = null;
        if (username != null && !username.equals("anonymousUser") && !username.equals("SYSTEM")) {
            user = userRepository.findByUsername(username).orElse(null);
        }
        String resolvedUsername = (username != null) ? username : "anonymousUser";
        logAction(user, resolvedUsername, action, module, entityId, oldValue, newValue, status, description, errorMessage);
    }

    @Override
    @Transactional
    public void logAction(User user, AuditAction action, AuditModule module, Long entityId, 
                           JsonNode oldValue, JsonNode newValue, AuditStatus status, String description, String errorMessage) {
        String username = (user != null) ? user.getUsername() : "anonymousUser";
        logAction(user, username, action, module, entityId, oldValue, newValue, status, description, errorMessage);
    }

    private void logAction(User user, String username, AuditAction action, AuditModule module, Long entityId,
                            JsonNode oldValue, JsonNode newValue, AuditStatus status, String description, String errorMessage) {
        String ipAddress = null;
        String userAgent = null;
        String requestMethod = null;
        String requestUri = null;

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            ipAddress = getClientIp(request);
            userAgent = request.getHeader("User-Agent");
            requestMethod = request.getMethod();
            requestUri = request.getRequestURI();
        } else {
            ipAddress = "SYSTEM";
            userAgent = "SYSTEM";
            requestMethod = "SYSTEM";
            requestUri = "SYSTEM/SCHEDULER";
        }

        AuditLog auditLog = AuditLog.builder()
                .user(user)
                .username(username)
                .action(action)
                .module(module)
                .entityId(entityId)
                .oldValue(oldValue)
                .newValue(newValue)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .requestMethod(requestMethod)
                .requestUri(requestUri)
                .status(status)
                .description(description)
                .errorMessage(errorMessage)
                .build();

        auditLogRepository.save(auditLog);

        log.info("[AUDIT LOG] Action: {}, Module: {}, Status: {}, User: {}, IP: {}, Method: {}, URI: {}",
                action, module, status, username, ipAddress, requestMethod, requestUri);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> searchLogs(String username, AuditModule module, AuditAction action, 
                                             AuditStatus status, LocalDateTime fromDate, LocalDateTime toDate, Pageable pageable) {
        Page<AuditLog> logs = auditLogRepository.searchLogs(username, module, action, status, fromDate, toDate, pageable);
        return logs.map(this::mapToResponse);
    }

    private AuditLogResponse mapToResponse(AuditLog log) {
        if (log == null) return null;
        return AuditLogResponse.builder()
                .id(log.getId())
                .username(log.getUsername())
                .action(log.getAction().name())
                .module(log.getModule().name())
                .entityId(log.getEntityId())
                .oldValue(log.getOldValue())
                .newValue(log.getNewValue())
                .ipAddress(log.getIpAddress())
                .userAgent(log.getUserAgent())
                .requestMethod(log.getRequestMethod())
                .requestUri(log.getRequestUri())
                .status(log.getStatus().name())
                .description(log.getDescription())
                .errorMessage(log.getErrorMessage())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null || xfHeader.isEmpty()) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }
}
