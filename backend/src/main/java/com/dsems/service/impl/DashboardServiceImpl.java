package com.dsems.service.impl;

import com.dsems.dto.CategoryStatsResponse;
import com.dsems.dto.DashboardStatsResponse;
import com.dsems.dto.ExpirationTrendResponse;
import com.dsems.enums.DocumentStatus;
import com.dsems.enums.NodeType;
import com.dsems.service.DashboardService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardServiceImpl implements DashboardService {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public DashboardStatsResponse getStats() {
        long totalDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false")
                .getSingleResult();

        long activeDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.status = :status")
                .setParameter("status", DocumentStatus.ACTIVE)
                .getSingleResult();

        // 1. Critical documents: ACTIVE and expirationDate is today
        long criticalDocs = ((Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM documents d " +
                "WHERE d.is_deleted = false " +
                "AND d.status = 'ACTIVE' " +
                "AND d.expiration_date = CURRENT_DATE")
                .getSingleResult()).longValue();

        // 2. Expiring documents: ACTIVE, expirationDate > today, and <= alertDays (excluding critical)
        long expiringDocs = ((Number) entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM documents d " +
                "JOIN nodes n ON d.id = n.id " +
                "LEFT JOIN alert_configs doc_cfg ON doc_cfg.document_id = d.id " +
                "LEFT JOIN alert_configs cat_cfg ON cat_cfg.node_id = n.parent_id " +
                "CROSS JOIN alert_configs glob_cfg " +
                "WHERE glob_cfg.config_type = 'GLOBAL' " +
                "AND d.is_deleted = false " +
                "AND d.status = 'ACTIVE' " +
                "AND d.expiration_date IS NOT NULL " +
                "AND d.expiration_date > CURRENT_DATE " +
                "AND (d.expiration_date - CURRENT_DATE) <= COALESCE(doc_cfg.alert_days, cat_cfg.alert_days, glob_cfg.alert_days)")
                .getSingleResult()).longValue();

        long expiredDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.status = :status")
                .setParameter("status", DocumentStatus.EXPIRED)
                .getSingleResult();

        long upcomingDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.status = :status")
                .setParameter("status", DocumentStatus.UPCOMING)
                .getSingleResult();

        long totalCategories = (long) entityManager.createQuery(
                "SELECT COUNT(n) FROM Node n WHERE n.type = :type")
                .setParameter("type", NodeType.FOLDER)
                .getSingleResult();

        return DashboardStatsResponse.builder()
                .totalDocuments(totalDocs)
                .activeDocuments(activeDocs)
                .expiringDocuments(expiringDocs)
                .criticalDocuments(criticalDocs)
                .expiredDocuments(expiredDocs)
                .upcomingDocuments(upcomingDocs)
                .totalCategories(totalCategories)
                .build();
    }


    @Override
    public List<CategoryStatsResponse> getTopCategories() {
        TypedQuery<CategoryStatsResponse> query = entityManager.createQuery(
                "SELECT new com.dsems.dto.CategoryStatsResponse(d.node.parent.id, d.node.parent.name, COUNT(d)) " +
                "FROM Document d " +
                "WHERE d.isDeleted = false AND d.node.parent IS NOT NULL " +
                "GROUP BY d.node.parent.id, d.node.parent.name " +
                "ORDER BY COUNT(d) DESC", CategoryStatsResponse.class);
        query.setMaxResults(10); // Lấy top 10 danh mục nhiều văn bản nhất
        return query.getResultList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ExpirationTrendResponse> getExpirationByMonth() {
        String sql = "SELECT TO_CHAR(expiration_date, 'YYYY-MM') as month_str, COUNT(*) as count_val " +
                     "FROM documents " +
                     "WHERE is_deleted = false " +
                     "GROUP BY month_str " +
                     "ORDER BY month_str ASC";

        List<Object[]> rows = entityManager.createNativeQuery(sql).getResultList();
        List<ExpirationTrendResponse> trend = new ArrayList<>();
        for (Object[] row : rows) {
            String month = (String) row[0];
            long count = ((Number) row[1]).longValue();
            trend.add(new ExpirationTrendResponse(month, count));
        }
        return trend;
    }
}
