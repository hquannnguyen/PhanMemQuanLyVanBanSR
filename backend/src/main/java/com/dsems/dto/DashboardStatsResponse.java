package com.dsems.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DashboardStatsResponse {
    private long totalDocuments;
    private long activeDocuments;
    private long expiringDocuments;
    private long criticalDocuments;
    private long expiredDocuments;
    private long upcomingDocuments;
    private long totalCategories;
}

