package com.kestrelcommerce.platform.order;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    @Query("""
            SELECT oi FROM OrderItem oi
            WHERE oi.order.id = :orderId
            ORDER BY oi.productName ASC
            """)
    List<OrderItem> findByOrderId(@Param("orderId") UUID orderId);

    @Query("""
            SELECT oi FROM OrderItem oi
            WHERE oi.order.id IN :orderIds
            """)
    List<OrderItem> findByOrderIdIn(@Param("orderIds") List<UUID> orderIds);

    @Query("""
            SELECT oi.product.id, oi.productSku, oi.productName, SUM(oi.quantity), SUM(oi.lineTotal)
            FROM OrderItem oi
            WHERE oi.order.status <> com.kestrelcommerce.platform.order.OrderStatus.CANCELLED
            GROUP BY oi.product.id, oi.productSku, oi.productName
            ORDER BY SUM(oi.lineTotal) DESC
            """)
    List<Object[]> findTopSellingProducts(Pageable pageable);
}
