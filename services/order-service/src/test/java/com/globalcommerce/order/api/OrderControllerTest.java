package com.globalcommerce.order.api;

import com.globalcommerce.order.service.OrderService;
import com.globalcommerce.order.api.CartController;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderControllerTest {
    @Test
    void cancelUsesAuthenticatedBuyer() {
        UUID orderId = UUID.randomUUID();
        var expected = new OrderService.Order(orderId, "CANCELLED", "USD", BigDecimal.ZERO, List.of());
        class RecordingOrderService extends OrderService {
            String buyer; UUID id;
            RecordingOrderService() { super(null); }
            @Override public Order cancel(String email, UUID requestedId) {
                buyer = email; id = requestedId; return expected;
            }
        }
        var orders = new RecordingOrderService();
        var controller = new OrderController(orders);
        var auth = new UsernamePasswordAuthenticationToken("buyer@example.com", "token");

        var actual = controller.cancel(auth, orderId);

        assertEquals(expected, actual);
        assertEquals("buyer@example.com", orders.buyer);
        assertEquals(orderId, orders.id);
    }

    @Test
    void cartCheckoutUsesAuthenticatedBuyerAndIdempotencyKey() {
        UUID orderId = UUID.randomUUID();
        var expected = new OrderService.Order(orderId, "CREATED", "USD", new BigDecimal("15.00"), List.of());
        class RecordingOrderService extends OrderService {
            String buyer; String key;
            RecordingOrderService() { super(null); }
            @Override public Order checkoutCart(String email, String idempotencyKey) {
                buyer = email; key = idempotencyKey; return expected;
            }
        }
        var orders = new RecordingOrderService();
        var controller = new CartController(orders);
        var auth = new UsernamePasswordAuthenticationToken("buyer@example.com", "token");

        var actual = controller.checkout(auth, "cart-order-1");

        assertEquals(expected, actual);
        assertEquals("buyer@example.com", orders.buyer);
        assertEquals("cart-order-1", orders.key);
    }

    @Test
    void checkoutUsesAuthenticatedBuyerAndPassesIdempotencyKey() {
        UUID productId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        var expected = new OrderService.Order(orderId, "CREATED", "USD", new BigDecimal("12.00"), List.of());
        class RecordingOrderService extends OrderService {
            String buyer; String key; List<RequestedItem> items;
            RecordingOrderService() { super(null); }
            @Override public Order create(String email, String idempotencyKey, List<RequestedItem> requested) {
                buyer = email; key = idempotencyKey; items = requested; return expected;
            }
        }
        var orders = new RecordingOrderService();
        var controller = new OrderController(orders);
        var auth = new UsernamePasswordAuthenticationToken("buyer@example.com", "token");

        var actual = controller.create(auth, "checkout-123",
                new OrderController.CreateOrderRequest(List.of(new OrderController.ItemRequest(productId, 2))));

        assertEquals(expected, actual);
        assertEquals("buyer@example.com", orders.buyer);
        assertEquals("checkout-123", orders.key);
        assertEquals(List.of(new OrderService.RequestedItem(productId, 2)), orders.items);
    }
}
