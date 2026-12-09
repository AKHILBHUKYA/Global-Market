package com.globalcommerce.catalog.repository;

import com.globalcommerce.catalog.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {
    Optional<Product> findBySku(String sku);
    List<Product> findByStatus(String status);
    Page<Product> findByStatus(String status, Pageable pageable);
    @Query("SELECT p FROM Product p WHERE p.status='ACTIVE' AND (:term = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :term, '%')) OR LOWER(p.description) LIKE LOWER(CONCAT('%', :term, '%')) OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :term, '%'))) AND (:categoryId IS NULL OR EXISTS (SELECT m.id FROM ProductCategoryMember m WHERE m.productId=p.productId AND m.categoryId=:categoryId)) AND (:minPrice IS NULL OR p.price >= :minPrice) AND (:maxPrice IS NULL OR p.price <= :maxPrice)")
    Page<Product> searchActive(@Param("term") String term, @Param("categoryId") UUID categoryId,
                               @Param("minPrice") java.math.BigDecimal minPrice,
                               @Param("maxPrice") java.math.BigDecimal maxPrice, Pageable pageable);
    List<Product> findAllByOrderByCreatedAtDesc();
    List<Product> findByStatusAndStockQuantityGreaterThan(String status, Integer stockQuantity);
    boolean existsBySku(String sku);
}


