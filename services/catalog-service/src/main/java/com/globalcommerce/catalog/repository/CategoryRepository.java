package com.globalcommerce.catalog.repository;

import com.globalcommerce.catalog.model.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<ProductCategory, UUID> {
    Optional<ProductCategory> findByNameIgnoreCase(String name);
    List<ProductCategory> findByParentCategoryId(UUID parentCategoryId);
    List<ProductCategory> findByParentCategoryIdOrderBySortOrderAsc(UUID parentCategoryId);
    List<ProductCategory> findAllByOrderBySortOrderAsc();
    boolean existsByNameIgnoreCase(String name);
}


