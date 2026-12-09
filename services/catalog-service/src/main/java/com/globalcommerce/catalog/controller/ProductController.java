package com.globalcommerce.catalog.controller;

import com.globalcommerce.catalog.model.Product;
import com.globalcommerce.catalog.repository.ProductRepository;
import com.globalcommerce.catalog.repository.ProductCategoryMemberRepository;
import com.globalcommerce.catalog.repository.CategoryRepository;
import com.globalcommerce.catalog.model.ProductCategoryMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;
import java.util.HashSet;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class ProductController {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ProductCategoryMemberRepository memberships;
    public ProductController(ProductRepository products, CategoryRepository categories,
                             ProductCategoryMemberRepository memberships) {
        this.products = products; this.categories = categories; this.memberships = memberships;
    }

    public record ProductRequest(@NotBlank @Size(max = 255) String name,
            @NotBlank @Size(max = 100) String sku, @NotNull @DecimalMin("0.00") BigDecimal price,
            @NotNull @Min(0) Integer stockQuantity, String description,
            @Size(max = 2048) @Pattern(regexp = "^https://[^\\s]+$", message = "imageUrl must be an HTTPS URL") String imageUrl) {
        public ProductRequest(String name, String sku, BigDecimal price, Integer stockQuantity, String description) {
            this(name, sku, price, stockQuantity, description, null);
        }
    }

    /** Public response intentionally omits internal cost and raw attribute fields. */
    public record ProductResponse(UUID productId, String name, String description, String sku,
            BigDecimal price, Integer stockQuantity, String status, LocalDateTime createdAt,
            LocalDateTime updatedAt, String imageUrl) {
        static ProductResponse from(Product p) {
            return new ProductResponse(p.getProductId(), p.getName(), p.getDescription(), p.getSku(),
                    p.getPrice(), p.getStockQuantity(), p.getStatus(), p.getCreatedAt(), p.getUpdatedAt(), p.getImageUrl());
        }
    }

    @GetMapping
    public Page<ProductResponse> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {
        if (page < 0 || size < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Page must be non-negative and size must be positive");
        if (!java.util.Set.of("createdAt", "name", "price").contains(sortBy))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sortBy must be createdAt, name, or price");
        Sort.Direction sortDirection = Sort.Direction.fromOptionalString(direction)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "direction must be asc or desc"));
        var pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(sortDirection, sortBy));
        // This is the public discovery endpoint: never expose draft/disabled listings.
        if (status != null && !status.isBlank()
                && !"ACTIVE".equals(status.trim().toUpperCase(java.util.Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Public product browsing only supports ACTIVE status");
        }
        if (q != null && q.length() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search query must be at most 100 characters");
        if ((minPrice != null && minPrice.signum() < 0) || (maxPrice != null && maxPrice.signum() < 0)
                || (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Price range must be non-negative and minPrice must not exceed maxPrice");
        String term = q == null || q.isBlank() ? "" : q.trim();
        return products.searchActive(term, categoryId, minPrice, maxPrice, pageable).map(ProductResponse::from);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable String id) { return ProductResponse.from(findProduct(id)); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        String sku = request.sku().trim();
        if (products.existsBySku(sku)) throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        Product product = new Product(request.name().trim(), sku, request.price(), request.stockQuantity());
        product.setDescription(request.description());
        product.setImageUrl(request.imageUrl());
        return ProductResponse.from(products.save(product));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ProductResponse update(@PathVariable String id, @Valid @RequestBody ProductRequest request) {
        Product product = findProductForMutation(id);
        String sku = request.sku().trim();
        if (!product.getSku().equalsIgnoreCase(sku) && products.existsBySku(sku))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        product.setName(request.name().trim()); product.setSku(sku); product.setPrice(request.price());
        product.setStockQuantity(request.stockQuantity()); product.setDescription(request.description());
        product.setImageUrl(request.imageUrl());
        return ProductResponse.from(products.save(product));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void delete(@PathVariable String id) { products.delete(findProductForMutation(id)); }

    @PutMapping("/{id}/categories")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public List<UUID> assignCategories(@PathVariable String id, @RequestBody List<UUID> categoryIds) {
        Product product = findProductForMutation(id);
        if (categoryIds == null || new HashSet<>(categoryIds).size() != categoryIds.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category IDs must be a unique list");
        for (UUID categoryId : categoryIds) {
            if (categoryId == null || !categories.existsById(categoryId))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Every category ID must exist");
        }
        memberships.deleteByProductId(product.getProductId());
        memberships.saveAll(categoryIds.stream().map(categoryId ->
                new ProductCategoryMember(product.getProductId(), categoryId)).toList());
        return List.copyOf(categoryIds);
    }

    private UUID parseId(String id) {
        try { return UUID.fromString(id); } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product id must be a UUID");
        }
    }

    private Product findProduct(String id) {
        Product product = findProductForMutation(id);
        if (!"ACTIVE".equals(product.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
        return product;
    }

    private Product findProductForMutation(String id) {
        return products.findById(parseId(id)).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }
}

