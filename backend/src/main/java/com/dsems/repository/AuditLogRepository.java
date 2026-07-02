package com.dsems.repository;

import com.dsems.entity.AuditLog;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;
import com.dsems.enums.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT al FROM AuditLog al WHERE " +
           "(:username IS NULL OR :username = '' OR LOWER(al.username) LIKE LOWER(CONCAT('%', :username, '%'))) AND " +
           "(:module IS NULL OR al.module = :module) AND " +
           "(:action IS NULL OR al.action = :action) AND " +
           "(:status IS NULL OR al.status = :status) AND " +
           "(cast(:fromDate as localdatetime) IS NULL OR al.createdAt >= :fromDate) AND " +
           "(cast(:toDate as localdatetime) IS NULL OR al.createdAt <= :toDate)")
    Page<AuditLog> searchLogs(
            @Param("username") String username,
            @Param("module") AuditModule module,
            @Param("action") AuditAction action,
            @Param("status") AuditStatus status,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable
    );
}
