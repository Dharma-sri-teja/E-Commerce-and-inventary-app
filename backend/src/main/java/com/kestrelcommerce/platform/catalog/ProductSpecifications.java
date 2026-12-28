package com.kestrelcommerce.platform.catalog;

import com.kestrelcommerce.platform.inventory.Inventory;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> filter(
            String query,
            UUID categoryId,
            String categorySlug,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Boolean inStockOnly,
            ProductStatus status
    ) {
        return (root, criteriaQuery, cb) -> {
            if (criteriaQuery != null && !Long.class.equals(criteriaQuery.getResultType())
                    && !long.class.equals(criteriaQuery.getResultType())) {
                root.fetch("category", JoinType.INNER);
            }

            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("sku")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (categorySlug != null && !categorySlug.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("category").get("slug")), categorySlug.trim().toLowerCase()));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            if (Boolean.TRUE.equals(inStockOnly) && criteriaQuery != null) {
                Subquery<UUID> invSubquery = criteriaQuery.subquery(UUID.class);
                Root<Inventory> invRoot = invSubquery.from(Inventory.class);
                invSubquery.select(invRoot.get("product").get("id"))
                        .where(
                                cb.equal(invRoot.get("product").get("id"), root.get("id")),
                                cb.greaterThan(invRoot.get("availableQuantity"), 0)
                        );
                predicates.add(cb.exists(invSubquery));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
