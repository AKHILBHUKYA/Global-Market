package com.globalcommerce.order.api;

import com.globalcommerce.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class WishlistControllerTest {
    private final FakeOrders orders = new FakeOrders();
    private final WishlistController controller = new WishlistController(orders);
    private final UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("buyer@example.com", "token");

    @Test void listsWishlistForAuthenticatedBuyer() {
        assertEquals(List.of(), controller.list(auth));
        assertEquals("buyer@example.com", orders.email);
    }

    @Test void addsProductForAuthenticatedBuyer() {
        UUID id = UUID.randomUUID();
        assertEquals(List.of(), controller.add(auth, id));
        assertEquals(id, orders.productId);
    }

    @Test void removesProductForAuthenticatedBuyer() {
        UUID id = UUID.randomUUID();
        assertEquals(List.of(), controller.remove(auth, id));
        assertEquals(id, orders.productId);
    }

    private static class FakeOrders extends OrderService {
        String email; UUID productId;
        FakeOrders() { super(null); }
        @Override public List<WishlistItem> wishlist(String value) { email = value; return List.of(); }
        @Override public List<WishlistItem> addToWishlist(String value, UUID id) { email = value; productId = id; return List.of(); }
        @Override public List<WishlistItem> removeFromWishlist(String value, UUID id) { email = value; productId = id; return List.of(); }
    }
}
