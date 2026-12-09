package com.globalcommerce.catalog.controller;

import com.globalcommerce.catalog.model.ProductCategory;
import com.globalcommerce.catalog.repository.CategoryRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog/categories")
public class CategoryController {
    private final CategoryRepository categories;

    public CategoryController(CategoryRepository categories) {
        this.categories = categories;
    }

    public record CategoryRequest(@NotBlank @Size(max = 255) String name,
                                  String description,
                                  String parentCategoryId,
                                  @Min(0) Integer sortOrder) {}

    @GetMapping
    public List<ProductCategory> list() {
        return categories.findAllByOrderBySortOrderAsc();
    }

    @GetMapping("/{id}")
    public ProductCategory get(@PathVariable String id) {
        return categories.findById(parseId(id))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ProductCategory create(@Valid @RequestBody CategoryRequest request) {
        ensureUniqueName(request.name(), null);
        ProductCategory category = new ProductCategory(request.name().trim(),
                request.sortOrder() == null ? 0 : request.sortOrder());
        category.setDescription(request.description());
        category.setParentCategoryId(validateParent(request.parentCategoryId(), null));
        return categories.save(category);
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ProductCategory update(@PathVariable String id, @Valid @RequestBody CategoryRequest request) {
        ProductCategory category = get(id);
        ensureUniqueName(request.name(), id);
        category.setName(request.name().trim());
        category.setDescription(request.description());
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setParentCategoryId(validateParent(request.parentCategoryId(), id));
        return categories.save(category);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void delete(@PathVariable String id) {
        ProductCategory category = get(id);
        if (!categories.findByParentCategoryId(category.getCategoryId()).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Move child categories before deleting");
        }
        categories.delete(category);
    }

    private void ensureUniqueName(String name, String currentId) {
        categories.findByNameIgnoreCase(name.trim()).filter(existing -> currentId == null || !existing.getCategoryId().toString().equals(currentId))
                .ifPresent(existing -> { throw new ResponseStatusException(HttpStatus.CONFLICT, "Category name already exists"); });
    }

    private UUID parseId(String id) {
        try { return UUID.fromString(id); } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category id must be a UUID");
        }
    }

    private UUID validateParent(String parentId, String currentId) {
        if (parentId == null || parentId.isBlank()) return null;
        UUID parsedParentId = parseId(parentId);
        UUID parsedCurrentId = currentId == null ? null : parseId(currentId);
        if (parsedParentId.equals(parsedCurrentId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A category cannot be its own parent");
        }
        UUID ancestorId = parsedParentId;
        java.util.Set<UUID> visited = new java.util.HashSet<>();
        while (ancestorId != null) {
            if (ancestorId.equals(parsedCurrentId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category hierarchy cannot contain a cycle");
            if (!visited.add(ancestorId)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Existing category hierarchy contains a cycle");
            ProductCategory ancestor = get(ancestorId.toString());
            ancestorId = ancestor.getParentCategoryId();
        }
        return parsedParentId;
    }
}




