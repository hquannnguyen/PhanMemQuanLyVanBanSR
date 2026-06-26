package com.dsems.service.impl;

import com.dsems.dto.CategoryStatsResponse;
import com.dsems.dto.DashboardStatsResponse;
import com.dsems.dto.ExpirationTrendResponse;
import com.dsems.entity.DocumentStatus;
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

        long expiringDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.status = :status")
                .setParameter("status", DocumentStatus.EXPIRING)
                .getSingleResult();

        long expiredDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.status = :status")
                .setParameter("status", DocumentStatus.EXPIRED)
                .getSingleResult();

        long upcomingDocs = (long) entityManager.createQuery(
                "SELECT COUNT(d) FROM Document d WHERE d.isDeleted = false AND d.status = :status")
                .setParameter("status", DocumentStatus.UPCOMING)
                .getSingleResult();

        long totalCategories = (long) entityManager.createQuery(
                "SELECT COUNT(c) FROM Category c WHERE c.isDeleted = false")
                .getSingleResult();

        return DashboardStatsResponse.builder()
                .totalDocuments(totalDocs)
                .activeDocuments(activeDocs)
                .expiringDocuments(expiringDocs)
                .expiredDocuments(expiredDocs)
                .upcomingDocuments(upcomingDocs)
                .totalCategories(totalCategories)
                .build();
    }

    @Override
    public List<CategoryStatsResponse> getTopCategories() {
        TypedQuery<CategoryStatsResponse> query = entityManager.createQuery(
                "SELECT new com.dsems.dto.CategoryStatsResponse(d.category.id, d.category.name, COUNT(d)) " +
                "FROM Document d " +
                "WHERE d.isDeleted = false " +
                "GROUP BY d.category.id, d.category.name " +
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
