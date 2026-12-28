package com.kestrelcommerce.platform.analytics;

import com.kestrelcommerce.platform.analytics.dto.DashboardAnalyticsResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/analytics")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Analytics", description = "Store KPIs, revenue trends, and inventory alert analytics")
public class AdminAnalyticsController {

    private final AdminAnalyticsService adminAnalyticsService;

    public AdminAnalyticsController(AdminAnalyticsService adminAnalyticsService) {
        this.adminAnalyticsService = adminAnalyticsService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Retrieve aggregated storefront and inventory metrics")
    public ResponseEntity<DashboardAnalyticsResponse> getDashboard(
            @RequestParam(defaultValue = "14") int days
    ) {
        return ResponseEntity.ok(adminAnalyticsService.getDashboardAnalytics(days));
    }
}
