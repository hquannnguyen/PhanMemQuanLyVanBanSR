package com.dsems.controller;

import com.dsems.dto.ApiResponse;
import com.dsems.dto.AuditLogResponse;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import com.dsems.enums.AuditStatus;
import com.dsems.service.AuditLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDateTime;

@RestController
@RequestMapping(EndpointConfig.AUDIT_LOGS_BASE)
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getAllLogs(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) AuditModule module,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) AuditStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate,
            Pageable pageable) {
        Page<AuditLogResponse> logs = auditLogService.searchLogs(username, module, action, status, fromDate, toDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(logs, "Lấy danh sách lịch sử tác động thành công"));
    }
}
