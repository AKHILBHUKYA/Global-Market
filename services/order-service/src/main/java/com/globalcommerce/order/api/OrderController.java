package com.globalcommerce.order.api;

import com.globalcommerce.order.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }

    public record ItemRequest(@NotNull UUID productId, @Min(1) int quantity) {}
    public record CreateOrderRequest(@NotNull @Size(min=1, max=50) List<@Valid ItemRequest> items) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderService.Order create(Authentication auth,
            @RequestHeader(value="Idempotency-Key", required=false) @Size(max=100) String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request) {
        var items = request.items().stream().map(i -> new OrderService.RequestedItem(i.productId(), i.quantity())).toList();
        return orders.create(auth.getName(), idempotencyKey, items);
    }

    @GetMapping
    public List<OrderService.Order> list(Authentication auth) { return orders.list(auth.getName()); }

    @GetMapping("/{id}")
    public OrderService.Order get(Authentication auth, @PathVariable UUID id) {
        return orders.getForEmail(auth.getName(), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderService.Order cancel(Authentication auth, @PathVariable UUID id) {
        return orders.cancel(auth.getName(), id);
    }
}
