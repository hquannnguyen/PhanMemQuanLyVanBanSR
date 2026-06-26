package com.dsems.service.impl;

import com.dsems.entity.AuditLog;
import com.dsems.entity.User;
import com.dsems.repository.AuditLogRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.dsems.dto.AuditLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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
    public void logAction(String username, String action, String entityType, Long entityId, Object oldValue, Object newValue) {
        User user = null;
        if (username != null && !username.equals("anonymousUser")) {
            user = userRepository.findByUsername(username).orElse(null);
        }
        logAction(user, action, entityType, entityId, oldValue, newValue);
    }

    @Override
    @Transactional
    public void logAction(User user, String action, String entityType, Long entityId, Object oldValue, Object newValue) {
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
        }

        AuditLog auditLog = AuditLog.builder()
                .user(user)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .oldValue(oldValue)
                .newValue(newValue)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .requestMethod(requestMethod)
                .requestUri(requestUri)
                .build();

        auditLogRepository.save(auditLog);

        log.info("[AUDIT LOG] Action: {}, Entity: {} [ID: {}], User: {}, IP: {}, Method: {}, URI: {}",
                action, entityType, entityId,
                user != null ? user.getUsername() : "SYSTEM/ANONYMOUS",
                ipAddress, requestMethod, requestUri);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAllLogs(Pageable pageable) {
        Page<AuditLog> logs = auditLogRepository.findAll(pageable);
        return logs.map(this::mapToResponse);
    }

    private AuditLogResponse mapToResponse(AuditLog log) {
        if (log == null) return null;
        return AuditLogResponse.builder()
                .id(log.getId())
                .username(log.getUser() != null ? log.getUser().getUsername() : "anonymousUser")
                .action(log.getAction())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .oldValue(log.getOldValue())
                .newValue(log.getNewValue())
                .ipAddress(log.getIpAddress())
                .userAgent(log.getUserAgent())
                .requestMethod(log.getRequestMethod())
                .requestUri(log.getRequestUri())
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
