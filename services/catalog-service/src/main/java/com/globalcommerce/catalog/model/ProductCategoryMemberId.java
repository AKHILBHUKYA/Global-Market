package com.globalcommerce.catalog.model;

import java.io.Serializable;
import java.util.UUID;

public class ProductCategoryMemberId implements Serializable {

    private UUID productId;
    private UUID categoryId;

    public ProductCategoryMemberId() {}

    public ProductCategoryMemberId(UUID productId, UUID categoryId) {
        this.productId = productId;
        this.categoryId = categoryId;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(UUID categoryId) {
        this.categoryId = categoryId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProductCategoryMemberId that = (ProductCategoryMemberId) o;
        return productId.equals(that.productId) && categoryId.equals(that.categoryId);
    }

    @Override
    public int hashCode() {
        return 31 * productId.hashCode() + categoryId.hashCode();
    }
}





