package com.dsems.service;

import com.dsems.dto.CategoryStatsResponse;
import com.dsems.dto.DashboardStatsResponse;
import com.dsems.dto.ExpirationTrendResponse;

import java.util.List;

public interface DashboardService {
    DashboardStatsResponse getStats();
    List<CategoryStatsResponse> getTopCategories();
    List<ExpirationTrendResponse> getExpirationByMonth();
}
