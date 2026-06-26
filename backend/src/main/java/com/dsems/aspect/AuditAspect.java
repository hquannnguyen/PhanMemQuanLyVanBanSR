package com.dsems.aspect;

import com.dsems.annotation.AuditAction;
import com.dsems.service.AuditLogService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditAspect {

    private final AuditLogService auditLogService;

    public AuditAspect(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @AfterReturning(value = "@annotation(auditAction)", returning = "result")
    public void auditMethod(JoinPoint joinPoint, AuditAction auditAction, Object result) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = (authentication != null) ? authentication.getName() : "anonymousUser";

        Long entityId = null;
        Object[] args = joinPoint.getArgs();
        for (Object arg : args) {
            if (arg instanceof Long) {
                entityId = (Long) arg;
                break;
            }
        }

        auditLogService.logAction(username, auditAction.action(), auditAction.entityType(), entityId, null, null);
    }
}
