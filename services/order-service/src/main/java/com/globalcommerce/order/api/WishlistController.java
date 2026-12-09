package com.globalcommerce.order.api;

import com.globalcommerce.order.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wishlist")
public class WishlistController {
    private final OrderService orders;
    public WishlistController(OrderService orders) { this.orders = orders; }

    @GetMapping
    public List<OrderService.WishlistItem> list(Authentication auth) { return orders.wishlist(auth.getName()); }

    @PostMapping("/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public List<OrderService.WishlistItem> add(Authentication auth, @PathVariable UUID productId) {
        return orders.addToWishlist(auth.getName(), productId);
    }

    @DeleteMapping("/{productId}")
    public List<OrderService.WishlistItem> remove(Authentication auth, @PathVariable UUID productId) {
        return orders.removeFromWishlist(auth.getName(), productId);
    }
}
