package com.kestrelcommerce.platform.inventory;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Inventory, UUID> {

    Optional<Inventory> findByProductId(UUID productId);

    List<Inventory> findByProductIdIn(Collection<UUID> productIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "5000"))
    @Query("SELECT i FROM Inventory i WHERE i.product.id = :productId")
    Optional<Inventory> findByProductIdForUpdate(@Param("productId") UUID productId);

    @Query(
            value = """
                    SELECT i FROM Inventory i
                    JOIN FETCH i.product p
                    JOIN FETCH p.category c
                    WHERE (:query IS NULL
                           OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(i.warehouseLocation, '')) LIKE LOWER(CONCAT('%', :query, '%')))
                      AND (:lowStockOnly = FALSE OR (i.availableQuantity > 0 AND i.availableQuantity <= i.reorderThreshold))
                      AND (:outOfStockOnly = FALSE OR i.availableQuantity = 0)
                    """,
            countQuery = """
                    SELECT COUNT(i) FROM Inventory i
                    JOIN i.product p
                    WHERE (:query IS NULL
                           OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :query, '%'))
                           OR LOWER(COALESCE(i.warehouseLocation, '')) LIKE LOWER(CONCAT('%', :query, '%')))
                      AND (:lowStockOnly = FALSE OR (i.availableQuantity > 0 AND i.availableQuantity <= i.reorderThreshold))
                      AND (:outOfStockOnly = FALSE OR i.availableQuantity = 0)
                    """
    )
    Page<Inventory> searchInventory(
            @Param("query") String query,
            @Param("lowStockOnly") boolean lowStockOnly,
            @Param("outOfStockOnly") boolean outOfStockOnly,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Inventory i
            JOIN FETCH i.product p
            JOIN FETCH p.category
            WHERE i.availableQuantity <= i.reorderThreshold
              AND p.status <> com.kestrelcommerce.platform.catalog.ProductStatus.ARCHIVED
            ORDER BY i.availableQuantity ASC, p.name ASC
            """)
    List<Inventory> findLowStockItems(Pageable pageable);

    @Query("""
            SELECT COUNT(i) FROM Inventory i
            JOIN i.product p
            WHERE i.availableQuantity <= i.reorderThreshold
              AND i.availableQuantity > 0
              AND p.status <> com.kestrelcommerce.platform.catalog.ProductStatus.ARCHIVED
            """)
    long countLowStock();

    @Query("""
            SELECT COUNT(i) FROM Inventory i
            JOIN i.product p
            WHERE i.availableQuantity = 0
              AND p.status <> com.kestrelcommerce.platform.catalog.ProductStatus.ARCHIVED
            """)
    long countOutOfStock();
}
