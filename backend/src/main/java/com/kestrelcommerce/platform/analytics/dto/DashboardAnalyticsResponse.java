package com.kestrelcommerce.platform.analytics.dto;

import com.kestrelcommerce.platform.order.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DashboardAnalyticsResponse(
        BigDecimal totalRevenue,
        long totalActiveOrders,
        long totalCancelledOrders,
        BigDecimal averageOrderValue,
        long totalCustomers,
        long activeProducts,
        long lowStockProducts,
        long outOfStockProducts,
        List<StatusCountDto> ordersByStatus,
        List<RevenuePointDto> revenueTrend,
        List<TopProductDto> topProducts,
        List<LowStockItemDto> lowStockAlerts,
        List<RecentOrderDto> recentOrders
) {
    public record StatusCountDto(OrderStatus status, long count) {
    }

    public record RevenuePointDto(String date, BigDecimal revenue, long orderCount) {
    }

    public record TopProductDto(
            UUID productId,
            String sku,
            String productName,
            long unitsSold,
            BigDecimal revenue
    ) {
    }

    public record LowStockItemDto(
            UUID productId,
            String sku,
            String productName,
            String categoryName,
            int availableQuantity,
            int reorderThreshold,
            String warehouseLocation
    ) {
    }

    public record RecentOrderDto(
            UUID orderId,
            String orderNumber,
            String customerName,
            String customerEmail,
            OrderStatus status,
            BigDecimal totalAmount,
            Instant createdAt
    ) {
    }
}
