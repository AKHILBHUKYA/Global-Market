package com.globalcommerce.catalog.controller;

import com.globalcommerce.catalog.model.ProductCategory;
import com.globalcommerce.catalog.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryControllerTest {
    @Mock CategoryRepository categories;
    @InjectMocks CategoryController controller;

    @Test
    void updateRejectsParentThatIsAlreadyDescendant() {
        UUID currentId = UUID.randomUUID(); UUID childId = UUID.randomUUID();
        ProductCategory current = new ProductCategory("A", 0); current.setCategoryId(currentId);
        ProductCategory child = new ProductCategory("B", 0); child.setCategoryId(childId); child.setParentCategoryId(currentId);
        when(categories.findById(currentId)).thenReturn(Optional.of(current));
        when(categories.findByNameIgnoreCase("A")).thenReturn(Optional.empty());
        when(categories.findById(childId)).thenReturn(Optional.of(child));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
                controller.update(currentId.toString(), new CategoryController.CategoryRequest("A", null, childId.toString(), 0)));
        assertEquals(400, error.getStatusCode().value());
        verify(categories, never()).save(any());
    }
}



