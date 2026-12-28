package com.kestrelcommerce.platform.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySlug(String slug);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, UUID id);

    boolean existsBySlugAndIdNot(String slug, UUID id);

    boolean existsByCategoryId(UUID categoryId);

    long countByStatus(ProductStatus status);

    @Query("SELECT p.category.id, COUNT(p) FROM Product p WHERE p.status = :status GROUP BY p.category.id")
    List<Object[]> countByCategoryAndStatus(@Param("status") ProductStatus status);

    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.id = :id")
    Optional<Product> findByIdWithCategory(@Param("id") UUID id);

    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.slug = :slug")
    Optional<Product> findBySlugWithCategory(@Param("slug") String slug);
}
