package com.dsems.aspect;

import com.dsems.annotation.Audit;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import com.dsems.enums.AuditStatus;
import com.dsems.service.AuditLogService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.EntityManager;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditAspect {

    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;

    public AuditAspect(AuditLogService auditLogService, ObjectMapper objectMapper, EntityManager entityManager) {
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
        this.entityManager = entityManager;
    }

    @Around("@annotation(audit)")
    public Object auditMethod(ProceedingJoinPoint joinPoint, Audit audit) throws Throwable {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = (authentication != null) ? authentication.getName() : "anonymousUser";

        Long entityId = null;
        Object[] args = joinPoint.getArgs();
        Object requestPayload = null;

        for (Object arg : args) {
            if (arg instanceof Long && entityId == null) {
                entityId = (Long) arg;
            } else if (arg != null && !arg.getClass().getName().startsWith("org.springframework")) {
                requestPayload = arg;
            }
        }

        JsonNode oldValue = null;
        JsonNode newValue = null;

        if (requestPayload != null) {
            newValue = createSnapshot(requestPayload);
        }

        // Lấy oldValue từ Database trước khi thực hiện UPDATE hoặc DELETE
        if ((audit.action() == AuditAction.UPDATE || audit.action() == AuditAction.DELETE) && entityId != null) {
            try {
                Class<?> entityClass = null;
                switch (audit.module()) {
                    case DOCUMENT:
                        entityClass = com.dsems.entity.Document.class;
                        break;
                    case CATEGORY:
                        entityClass = com.dsems.entity.Node.class;
                        break;
                    case USER:
                        entityClass = com.dsems.entity.User.class;
                        break;
                    case EVALUATION:
                        entityClass = com.dsems.entity.EvaluationReport.class;
                        break;
                }
                if (entityClass != null) {
                    Object entity = entityManager.find(entityClass, entityId);
                    if (entity != null) {
                        oldValue = createSnapshot(entity);
                    }
                }
            } catch (Exception ignored) {}
        }

        try {
            Object result = joinPoint.proceed();

            if (entityId == null && result != null) {
                try {
                    java.lang.reflect.Method getIdMethod = result.getClass().getMethod("getId");
                    entityId = (Long) getIdMethod.invoke(result);
                } catch (Exception ignored) {}
            }

            auditLogService.logAction(
                    username,
                    audit.action(),
                    audit.module(),
                    entityId,
                    oldValue,
                    newValue,
                    AuditStatus.SUCCESS,
                    audit.description(),
                    null
            );

            return result;
        } catch (Throwable ex) {
            auditLogService.logAction(
                    username,
                    audit.action(),
                    audit.module(),
                    entityId,
                    oldValue,
                    newValue,
                    AuditStatus.FAILED,
                    audit.description(),
                    ex.getMessage()
            );
            throw ex;
        }
    }

    private JsonNode createSnapshot(Object payload) {
        try {
            if (payload == null) return null;
            ObjectNode snapshot = objectMapper.createObjectNode();

            Class<?> clazz = payload.getClass();
            if (payload instanceof org.hibernate.proxy.HibernateProxy) {
                clazz = ((org.hibernate.proxy.HibernateProxy) payload)
                        .getHibernateLazyInitializer().getPersistentClass();
            }

            for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }
                field.setAccessible(true);
                Object val = field.get(payload);
                if (val == null) {
                    continue;
                }
                String name = field.getName();
                if (name.toLowerCase().contains("password")) {
                    continue;
                }

                if (val instanceof String || val instanceof Number || val instanceof Boolean || val instanceof Enum ||
                        val instanceof java.time.temporal.Temporal || val instanceof java.util.Date) {
                    snapshot.put(name, val.toString());
                }
            }
            return snapshot;
        } catch (Exception e) {
            return null;
        }
    }
}
