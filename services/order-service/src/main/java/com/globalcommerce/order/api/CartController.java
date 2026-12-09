package com.globalcommerce.order.api;

import com.globalcommerce.order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final OrderService orders;
    public CartController(OrderService orders) { this.orders = orders; }

    public record QuantityRequest(@NotNull @Min(1) @Max(10000) Integer quantity) {}

    @GetMapping
    public OrderService.Cart get(Authentication auth) { return orders.cart(auth.getName()); }

    @PutMapping("/items/{productId}")
    public OrderService.Cart put(Authentication auth, @PathVariable UUID productId,
                                 @Valid @RequestBody QuantityRequest request) {
        return orders.putCartItem(auth.getName(), productId, request.quantity());
    }

    @DeleteMapping("/items/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication auth, @PathVariable UUID productId) {
        orders.removeCartItem(auth.getName(), productId);
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderService.Order checkout(Authentication auth,
            @RequestHeader(value="Idempotency-Key", required=false) @Size(max=100) String idempotencyKey) {
        return orders.checkoutCart(auth.getName(), idempotencyKey);
    }
}
