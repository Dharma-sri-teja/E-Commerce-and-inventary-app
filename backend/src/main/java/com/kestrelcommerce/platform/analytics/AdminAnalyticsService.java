package com.kestrelcommerce.platform.analytics;

import com.kestrelcommerce.platform.analytics.dto.DashboardAnalyticsResponse;
import com.kestrelcommerce.platform.analytics.dto.DashboardAnalyticsResponse.*;
import com.kestrelcommerce.platform.catalog.ProductRepository;
import com.kestrelcommerce.platform.catalog.ProductStatus;
import com.kestrelcommerce.platform.inventory.InventoryRepository;
import com.kestrelcommerce.platform.order.Order;
import com.kestrelcommerce.platform.order.OrderItemRepository;
import com.kestrelcommerce.platform.order.OrderRepository;
import com.kestrelcommerce.platform.order.OrderStatus;
import com.kestrelcommerce.platform.user.UserRepository;
import com.kestrelcommerce.platform.user.UserRole;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AdminAnalyticsService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    public AdminAnalyticsService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            InventoryRepository inventoryRepository,
            UserRepository userRepository
    ) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getDashboardAnalytics(int days) {
        int windowDays = Math.min(Math.max(days, 7), 90);
        BigDecimal totalRevenue = orderRepository.sumGrossRevenue().setScale(2, RoundingMode.HALF_UP);
        long activeOrders = orderRepository.countActiveOrders();

        Map<OrderStatus, Long> statusMap = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            statusMap.put(status, 0L);
        }
        for (Object[] row : orderRepository.countGroupedByStatus()) {
            statusMap.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        long cancelledOrders = statusMap.getOrDefault(OrderStatus.CANCELLED, 0L);

        BigDecimal aov = activeOrders == 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : totalRevenue.divide(BigDecimal.valueOf(activeOrders), 2, RoundingMode.HALF_UP);

        long totalCustomers = userRepository.countByRole(UserRole.CUSTOMER);
        long activeProducts = productRepository.countByStatus(ProductStatus.ACTIVE);
        long lowStockProducts = inventoryRepository.countLowStock();
        long outOfStockProducts = inventoryRepository.countOutOfStock();

        List<StatusCountDto> ordersByStatus = Arrays.stream(OrderStatus.values())
                .map(status -> new StatusCountDto(status, statusMap.getOrDefault(status, 0L)))
                .toList();

        // Build continuous daily revenue series in UTC so charts have zero missing dates.
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate startDate = today.minusDays(windowDays - 1L);
        Instant since = startDate.atStartOfDay(ZoneOffset.UTC).toInstant();

        Map<LocalDate, BigDecimal> dailyRevenue = new LinkedHashMap<>();
        Map<LocalDate, Long> dailyCount = new LinkedHashMap<>();
        for (int i = 0; i < windowDays; i++) {
            LocalDate day = startDate.plusDays(i);
            dailyRevenue.put(day, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            dailyCount.put(day, 0L);
        }
        for (Order order : orderRepository.findActiveOrdersSince(since)) {
            LocalDate day = order.getCreatedAt().truncatedTo(ChronoUnit.DAYS).atZone(ZoneOffset.UTC).toLocalDate();
            if (dailyRevenue.containsKey(day)) {
                dailyRevenue.merge(day, order.getTotalAmount(), BigDecimal::add);
                dailyCount.merge(day, 1L, Long::sum);
            }
        }

        List<RevenuePointDto> revenueTrend = dailyRevenue.entrySet().stream()
                .map(entry -> new RevenuePointDto(
                        entry.getKey().toString(),
                        entry.getValue().setScale(2, RoundingMode.HALF_UP),
                        dailyCount.getOrDefault(entry.getKey(), 0L)
                ))
                .toList();

        List<TopProductDto> topProducts = orderItemRepository.findTopSellingProducts(PageRequest.of(0, 6)).stream()
                .map(row -> new TopProductDto(
                        (UUID) row[0],
                        (String) row[1],
                        (String) row[2],
                        ((Number) row[3]).longValue(),
                        ((BigDecimal) row[4]).setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        List<LowStockItemDto> lowStockAlerts = inventoryRepository.findLowStockItems(PageRequest.of(0, 8)).stream()
                .map(inv -> new LowStockItemDto(
                        inv.getProduct().getId(),
                        inv.getProduct().getSku(),
                        inv.getProduct().getName(),
                        inv.getProduct().getCategory().getName(),
                        inv.getAvailableQuantity(),
                        inv.getReorderThreshold(),
                        inv.getWarehouseLocation()
                ))
                .toList();

        List<RecentOrderDto> recentOrders = orderRepository.findRecentOrders(PageRequest.of(0, 6)).stream()
                .map(order -> new RecentOrderDto(
                        order.getId(),
                        order.getOrderNumber(),
                        order.getUser().getFullName(),
                        order.getUser().getEmail(),
                        order.getStatus(),
                        order.getTotalAmount().setScale(2, RoundingMode.HALF_UP),
                        order.getCreatedAt()
                ))
                .toList();

        return new DashboardAnalyticsResponse(
                totalRevenue,
                activeOrders,
                cancelledOrders,
                aov,
                totalCustomers,
                activeProducts,
                lowStockProducts,
                outOfStockProducts,
                ordersByStatus,
                revenueTrend,
                topProducts,
                lowStockAlerts,
                recentOrders
        );
    }
}
