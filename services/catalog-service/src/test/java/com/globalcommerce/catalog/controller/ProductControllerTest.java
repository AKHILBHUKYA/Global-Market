package com.globalcommerce.catalog.controller;

import com.globalcommerce.catalog.model.Product;
import com.globalcommerce.catalog.repository.ProductRepository;
import com.globalcommerce.catalog.repository.CategoryRepository;
import com.globalcommerce.catalog.repository.ProductCategoryMemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {
    @Mock ProductRepository products;
    @Mock CategoryRepository categories;
    @Mock ProductCategoryMemberRepository memberships;
    @InjectMocks ProductController controller;

    @Test
    void listUsesBoundedPageQuery() {
        when(products.searchActive(eq(""), isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        assertTrue(controller.list(0, 1000, null, null, null, null, null, "createdAt", "desc").isEmpty());
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(products).searchActive(eq(""), isNull(), isNull(), isNull(), captor.capture());
        verify(products, never()).findAll(any(Pageable.class));
        assertEquals(100, captor.getValue().getPageSize());
    }

    @Test
    void createSavesValidProduct() {
        when(products.existsBySku("SKU-1")).thenReturn(false);
        when(products.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        ProductController.ProductResponse result = controller.create(new ProductController.ProductRequest(
                " Tea ", " SKU-1 ", new BigDecimal("10.50"), 5, "Green tea"));

        assertEquals("Tea", result.name());
        assertEquals("SKU-1", result.sku());
        assertEquals(new BigDecimal("10.50"), result.price());
        assertEquals(5, result.stockQuantity());
        assertFalse(result.toString().contains("costPrice"));
    }

    @Test
    void publicBrowsingCannotRequestInactiveProducts() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.list(0, 20, "DRAFT", null, null, null, null, "createdAt", "desc"));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(products);
    }

    @Test
    void searchTrimsTermAndLimitsQueryLength() {
        when(products.searchActive(eq("green tea"), isNull(), isNull(), isNull(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));
        assertTrue(controller.list(0, 20, null, " green tea ", null, null, null, "createdAt", "desc").isEmpty());
        verify(products).searchActive(eq("green tea"), isNull(), isNull(), isNull(), any(Pageable.class));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.list(0, 20, null, "x".repeat(101), null, null, null, "createdAt", "desc"));
        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void sortFieldAndDirectionAreValidated() {
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.list(0, 20, null, null, null, null, null, "costPrice", "asc")).getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> controller.list(0, 20, null, null, null, null, null, "price", "sideways")).getStatusCode().value());
        verifyNoInteractions(products);
    }

    @Test
    void duplicateSkuIsRejected() {
        when(products.existsBySku("SKU-1")).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
                controller.create(new ProductController.ProductRequest(
                        "Tea", "SKU-1", new BigDecimal("10.50"), 5, null)));
        assertEquals(409, error.getStatusCode().value());
        verify(products, never()).save(any());
    }

    @Test
    void priceRangeIsPassedToActiveSearchAndInvertedRangeRejected() {
        when(products.searchActive(eq(""), isNull(), eq(new BigDecimal("5")), eq(new BigDecimal("20")), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        assertTrue(controller.list(0, 20, null, null, null, new BigDecimal("5"), new BigDecimal("20"), "price", "asc").isEmpty());
        verify(products).searchActive(eq(""), isNull(), eq(new BigDecimal("5")), eq(new BigDecimal("20")), any(Pageable.class));
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> controller.list(
                0, 20, null, null, null, new BigDecimal("21"), new BigDecimal("20"), "price", "asc"))
                .getStatusCode().value());
    }

    @Test
    void categoryAssignmentReplacesMembershipsAfterValidatingReferences() {
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Product product = new Product("Tea", "SKU-1", new BigDecimal("10.50"), 5);
        product.setProductId(productId);
        when(products.findById(productId)).thenReturn(java.util.Optional.of(product));
        when(categories.existsById(categoryId)).thenReturn(true);
        when(memberships.saveAll(any())).thenAnswer(call -> call.getArgument(0));

        assertEquals(List.of(categoryId), controller.assignCategories(productId.toString(), List.of(categoryId)));
        verify(memberships).deleteByProductId(productId);
        verify(memberships).saveAll(any());
    }
}






