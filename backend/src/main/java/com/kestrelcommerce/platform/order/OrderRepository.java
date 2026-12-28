package com.kestrelcommerce.platform.order;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.user
            LEFT JOIN FETCH o.payment
            WHERE o.id = :id
            """)
    Optional<Order> findDetailById(@Param("id") UUID id);

    @Query(
            value = """
                    SELECT o FROM Order o
                    JOIN FETCH o.user u
                    LEFT JOIN FETCH o.payment p
                    WHERE o.user.id = :userId
                    """,
            countQuery = "SELECT COUNT(o) FROM Order o WHERE o.user.id = :userId"
    )
    Page<Order> findByUserIdWithDetails(@Param("userId") UUID userId, Pageable pageable);

    @Query(
            value = """
                    SELECT o FROM Order o
                    JOIN FETCH o.user u
                    LEFT JOIN FETCH o.payment p
                    WHERE (:status IS NULL OR o.status = :status)
                      AND (:query IS NULL
                           OR LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :query, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(o) FROM Order o
                    JOIN o.user u
                    WHERE (:status IS NULL OR o.status = :status)
                      AND (:query IS NULL
                           OR LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(u.email) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :query, '%')))
                    """
    )
    Page<Order> searchAdminOrders(
            @Param("status") OrderStatus status,
            @Param("query") String query,
            Pageable pageable
    );

    @Query("""
            SELECT COALESCE(SUM(o.totalAmount), 0)
            FROM Order o
            WHERE o.status <> com.kestrelcommerce.platform.order.OrderStatus.CANCELLED
            """)
    BigDecimal sumGrossRevenue();

    @Query("""
            SELECT COUNT(o) FROM Order o
            WHERE o.status <> com.kestrelcommerce.platform.order.OrderStatus.CANCELLED
            """)
    long countActiveOrders();

    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countGroupedByStatus();

    @Query("""
            SELECT o.user.id, COUNT(o), COALESCE(SUM(CASE WHEN o.status <> com.kestrelcommerce.platform.order.OrderStatus.CANCELLED THEN o.totalAmount ELSE 0 END), 0)
            FROM Order o
            WHERE o.user.id IN :userIds
            GROUP BY o.user.id
            """)
    List<Object[]> summarizeByUserIds(@Param("userIds") List<UUID> userIds);

    @Query("""
            SELECT o FROM Order o
            WHERE o.status <> com.kestrelcommerce.platform.order.OrderStatus.CANCELLED
              AND o.createdAt >= :since
            ORDER BY o.createdAt ASC
            """)
    List<Order> findActiveOrdersSince(@Param("since") Instant since);

    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.user
            LEFT JOIN FETCH o.payment
            ORDER BY o.createdAt DESC
            """)
    List<Order> findRecentOrders(Pageable pageable);
}
