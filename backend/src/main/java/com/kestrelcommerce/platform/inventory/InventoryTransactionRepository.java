package com.kestrelcommerce.platform.inventory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, UUID> {

    @Query(
            value = """
                    SELECT t FROM InventoryTransaction t
                    JOIN FETCH t.product p
                    LEFT JOIN FETCH t.performedBy u
                    WHERE (:productId IS NULL OR p.id = :productId)
                      AND (:type IS NULL OR t.transactionType = :type)
                    """,
            countQuery = """
                    SELECT COUNT(t) FROM InventoryTransaction t
                    WHERE (:productId IS NULL OR t.product.id = :productId)
                      AND (:type IS NULL OR t.transactionType = :type)
                    """
    )
    Page<InventoryTransaction> searchTransactions(
            @Param("productId") UUID productId,
            @Param("type") InventoryTransactionType type,
            Pageable pageable
    );
}
