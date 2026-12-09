package com.globalcommerce.catalog.repository;

import com.globalcommerce.catalog.model.ProductCategoryMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ProductCategoryMemberRepository extends JpaRepository<ProductCategoryMember, UUID> {
    void deleteByProductId(UUID productId);
}
