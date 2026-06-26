package com.dsems;

import com.dsems.entity.AuditLog;
import com.dsems.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@SpringBootTest
public class DatabaseTest {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    @Transactional
    public void printAuditLogs() {
        List<AuditLog> logs = auditLogRepository.findAll();
        System.out.println("=== AUDIT LOGS IN DATABASE ===");
        for (AuditLog log : logs) {
            String username = log.getUser() != null ? log.getUser().getUsername() : "SYSTEM";
            System.out.println("ID: " + log.getId() +
                    ", User: " + username +
                    ", Action: " + log.getAction() +
                    ", Entity: " + log.getEntityType() +
                    ", EntityId: " + log.getEntityId() +
                    ", Method: " + log.getRequestMethod() +
                    ", URI: " + log.getRequestUri());
            System.out.println("  Old: " + log.getOldValue());
            System.out.println("  New: " + log.getNewValue());
        }
        System.out.println("==============================");
    }

    @Autowired
    private com.dsems.repository.UserRepository userRepository;

    @Test
    public void printUsers() {
        System.out.println("=== USERS IN DATABASE ===");
        userRepository.findAll().forEach(u -> {
            System.out.println("Username: " + u.getUsername() + ", Email: " + u.getEmail() + ", Fullname: " + u.getFullName() + ", ForceChangePassword: " + u.isForceChangePassword());
        });
        System.out.println("=========================");
    }
}
