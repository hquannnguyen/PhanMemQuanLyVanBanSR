package com.dsems.controller;

import com.dsems.dto.ApiResponse;
import com.dsems.dto.CategoryStatsResponse;
import com.dsems.dto.DashboardStatsResponse;
import com.dsems.dto.ExpirationTrendResponse;
import com.dsems.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping(EndpointConfig.DASHBOARD_BASE)
@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> getStats() {
        DashboardStatsResponse stats = dashboardService.getStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "Lấy số liệu thống kê thành công"));
    }

    @GetMapping("/top-categories")
    public ResponseEntity<ApiResponse<List<CategoryStatsResponse>>> getTopCategories() {
        List<CategoryStatsResponse> topCategories = dashboardService.getTopCategories();
        return ResponseEntity.ok(ApiResponse.success(topCategories, "Lấy danh mục tiêu biểu thành công"));
    }

    @GetMapping("/expiration-trend")
    public ResponseEntity<ApiResponse<List<ExpirationTrendResponse>>> getExpirationTrend() {
        List<ExpirationTrendResponse> trend = dashboardService.getExpirationByMonth();
        return ResponseEntity.ok(ApiResponse.success(trend, "Lấy xu hướng hết hạn thành công"));
    }
}
