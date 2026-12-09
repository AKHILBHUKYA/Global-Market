package com.globalcommerce.order.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Comparator;

@Service
public class OrderService {
    private final JdbcTemplate jdbc;
    public OrderService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record RequestedItem(UUID productId, int quantity) {}
    public record Item(UUID productId, String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record Order(UUID orderId, String status, String currency, BigDecimal grandTotal, List<Item> items) {}
    public record CartItem(UUID productId, String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record Cart(List<CartItem> items, BigDecimal grandTotal) {}
    public record WishlistItem(UUID productId, String name, String description, BigDecimal price, String sku) {}

    @Transactional(readOnly = true)
    public List<WishlistItem> wishlist(String email) {
        UUID partyId = findParty(email);
        return List.copyOf(jdbc.query("SELECT p.product_id,p.name,p.description,p.price,p.sku FROM buyer_wishlist_item w JOIN product p ON p.product_id=w.product_id WHERE w.party_id=? AND p.status='ACTIVE' ORDER BY w.created_at DESC",
                (rs, n) -> new WishlistItem(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getBigDecimal(4), rs.getString(5)), partyId));
    }

    @Transactional
    public List<WishlistItem> addToWishlist(String email, UUID productId) {
        if (productId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product ID is required");
        UUID partyId = findParty(email);
        Integer active = jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE product_id=? AND status='ACTIVE'", Integer.class, productId);
        if (active == null || active == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "An active product was not found");
        jdbc.update("INSERT INTO buyer_wishlist_item(party_id,product_id) VALUES (?,?) ON CONFLICT DO NOTHING", partyId, productId);
        return wishlist(email);
    }

    @Transactional
    public List<WishlistItem> removeFromWishlist(String email, UUID productId) {
        UUID partyId = findParty(email);
        jdbc.update("DELETE FROM buyer_wishlist_item WHERE party_id=? AND product_id=?", partyId, productId);
        return wishlist(email);
    }

    @Transactional
    public Order create(String email, String idempotencyKey, List<RequestedItem> requested) {
        UUID partyId = findParty(email);
        idempotencyKey = blankToNull(idempotencyKey);
        // Serialize this buyer's checkout attempts so concurrent retries cannot race the idempotency lookup.
        jdbc.queryForObject("SELECT party_id FROM party WHERE party_id=? FOR UPDATE", UUID.class, partyId);
        if (idempotencyKey != null) {
            List<UUID> prior = jdbc.query("SELECT order_id FROM order_header WHERE party_id=? AND idempotency_key=?",
                    (rs, n) -> rs.getObject(1, UUID.class), partyId, idempotencyKey);
            if (!prior.isEmpty()) return get(partyId, prior.get(0));
        }
        if (requested == null || requested.isEmpty() || requested.size() > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An order must contain between 1 and 50 items");
        for (RequestedItem item : requested) {
            if (item == null || item.productId() == null || item.quantity() < 1 || item.quantity() > 10000)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each item needs a product ID and quantity from 1 to 10000");
        }
        UUID orderId = UUID.randomUUID();
        BigDecimal grandTotal = BigDecimal.ZERO;
        List<Item> items = new ArrayList<>();
        List<RequestedItem> lockOrdered = new ArrayList<>(requested);
        lockOrdered.sort(Comparator.comparing(item -> item == null || item.productId() == null ? new UUID(0, 0) : item.productId()));
        for (RequestedItem request : lockOrdered) {
            ProductRow product = jdbc.query("SELECT product_id, name, price FROM product WHERE product_id=? AND status='ACTIVE' FOR UPDATE",
                    rs -> rs.next() ? new ProductRow(rs.getObject("product_id", UUID.class), rs.getString("name"), rs.getBigDecimal("price")) : null,
                    request.productId());
            if (product == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "An active product was not found");
            int changed = jdbc.update("UPDATE product SET stock_quantity=stock_quantity-?, updated_at=CURRENT_TIMESTAMP WHERE product_id=? AND status='ACTIVE' AND stock_quantity>=?",
                    request.quantity(), request.productId(), request.quantity());
            if (changed != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient stock for " + product.name());
            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(request.quantity()));
            grandTotal = grandTotal.add(lineTotal);
            items.add(new Item(product.id(), product.name(), request.quantity(), product.price(), lineTotal));
        }
        jdbc.update("INSERT INTO order_header(order_id,order_type,party_id,status_id,currency_uom_id,grand_total,idempotency_key) VALUES (?,'SALES',?,'CREATED','USD',?,?)",
                orderId, partyId, grandTotal, idempotencyKey);
        for (Item item : items) jdbc.update("INSERT INTO order_item(order_item_id,order_id,product_id,quantity,unit_price) VALUES (?,?,?,?,?)",
                UUID.randomUUID(), orderId, item.productId(), item.quantity(), item.unitPrice());
        return new Order(orderId, "CREATED", "USD", grandTotal, List.copyOf(items));
    }

    @Transactional(readOnly = true)
    public Cart cart(String email) {
        UUID partyId = findParty(email);
        List<CartItem> items = jdbc.query("SELECT c.product_id,p.name,c.quantity,p.price FROM shopping_cart_item c JOIN product p ON p.product_id=c.product_id WHERE c.party_id=? AND p.status='ACTIVE' ORDER BY c.created_at",
                (rs, n) -> {
                    int quantity = rs.getInt("quantity");
                    BigDecimal price = rs.getBigDecimal("price");
                    return new CartItem(rs.getObject("product_id", UUID.class), rs.getString("name"), quantity,
                            price, price.multiply(BigDecimal.valueOf(quantity)));
                }, partyId);
        return new Cart(List.copyOf(items), items.stream().map(CartItem::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Transactional
    public Cart putCartItem(String email, UUID productId, int quantity) {
        if (productId == null || quantity < 1 || quantity > 10000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product ID and quantity from 1 to 10000 are required");
        UUID partyId = findParty(email);
        lockParty(partyId);
        Integer available = jdbc.query("SELECT stock_quantity FROM product WHERE product_id=? AND status='ACTIVE' FOR UPDATE",
                rs -> rs.next() ? rs.getInt(1) : null, productId);
        if (available == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "An active product was not found");
        if (quantity > available)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Requested quantity exceeds available stock");
        jdbc.update("INSERT INTO shopping_cart_item(party_id,product_id,quantity) VALUES (?,?,?) ON CONFLICT(party_id,product_id) DO UPDATE SET quantity=EXCLUDED.quantity, updated_at=CURRENT_TIMESTAMP",
                partyId, productId, quantity);
        return cart(email);
    }

    @Transactional
    public void removeCartItem(String email, UUID productId) {
        UUID partyId = findParty(email);
        lockParty(partyId);
        jdbc.update("DELETE FROM shopping_cart_item WHERE party_id=? AND product_id=?", partyId, productId);
    }

    @Transactional
    public Order checkoutCart(String email, String idempotencyKey) {
        UUID partyId = findParty(email);
        lockParty(partyId);
        int totalItems = jdbc.queryForObject("SELECT COUNT(*) FROM shopping_cart_item WHERE party_id=?", Integer.class, partyId);
        List<RequestedItem> requested = jdbc.query("SELECT c.product_id,c.quantity FROM shopping_cart_item c JOIN product p ON p.product_id=c.product_id AND p.status='ACTIVE' WHERE c.party_id=? ORDER BY c.product_id",
                (rs, n) -> new RequestedItem(rs.getObject(1, UUID.class), rs.getInt(2)), partyId);
        if (requested.size() != totalItems)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cart contains products that are no longer active; remove them before checkout");
        Order order = create(email, idempotencyKey, requested);
        jdbc.update("DELETE FROM shopping_cart_item WHERE party_id=?", partyId);
        return order;
    }

    @Transactional
    public Order cancel(String email, UUID orderId) {
        UUID partyId = findParty(email);
        List<String> statuses = jdbc.query(
                "SELECT status_id FROM order_header WHERE order_id=? AND party_id=? FOR UPDATE",
                (rs, n) -> rs.getString(1), orderId, partyId);
        if (statuses.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
        String status = statuses.get(0);
        if ("CANCELLED".equals(status)) return get(partyId, orderId);
        if (!"CREATED".equals(status))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only unpaid created orders can be cancelled");

        List<StockRestore> lines = jdbc.query("SELECT product_id, quantity FROM order_item WHERE order_id=? ORDER BY product_id",
                (rs, n) -> new StockRestore(rs.getObject(1, UUID.class), rs.getBigDecimal(2).intValueExact()), orderId);
        for (StockRestore line : lines) {
            jdbc.update("UPDATE product SET stock_quantity=stock_quantity+?, updated_at=CURRENT_TIMESTAMP WHERE product_id=?",
                    line.quantity(), line.productId());
        }
        jdbc.update("UPDATE order_header SET status_id='CANCELLED', updated_at=CURRENT_TIMESTAMP WHERE order_id=? AND party_id=?",
                orderId, partyId);
        return get(partyId, orderId);
    }

    @Transactional(readOnly = true)
    public List<Order> list(String email) {
        UUID partyId = findParty(email);
        List<UUID> ids = jdbc.query("SELECT order_id FROM order_header WHERE party_id=? ORDER BY created_at DESC LIMIT 100",
                (rs, n) -> rs.getObject(1, UUID.class), partyId);
        List<Order> orders = new ArrayList<>(ids.size());
        for (UUID id : ids) orders.add(get(partyId, id));
        return List.copyOf(orders);
    }

    @Transactional(readOnly = true)
    public Order getForEmail(String email, UUID orderId) { return get(findParty(email), orderId); }

    private Order get(UUID partyId, UUID orderId) {
        List<OrderHead> heads = jdbc.query("SELECT order_id,status_id,currency_uom_id,grand_total FROM order_header WHERE order_id=? AND party_id=?",
                (rs, n) -> new OrderHead(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getBigDecimal(4)), orderId, partyId);
        if (heads.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
        List<Item> items = jdbc.query("SELECT i.product_id,p.name,i.quantity,i.unit_price FROM order_item i JOIN product p ON p.product_id=i.product_id WHERE i.order_id=? ORDER BY i.created_at",
                (rs, n) -> { int quantity = rs.getBigDecimal("quantity").intValue(); BigDecimal price = rs.getBigDecimal("unit_price");
                    return new Item(rs.getObject("product_id", UUID.class), rs.getString("name"), quantity, price, price.multiply(BigDecimal.valueOf(quantity))); }, orderId);
        OrderHead h = heads.get(0); return new Order(h.id(), h.status(), h.currency(), h.total(), List.copyOf(items));
    }

    private void lockParty(UUID partyId) {
        jdbc.queryForObject("SELECT party_id FROM party WHERE party_id=? FOR UPDATE", UUID.class, partyId);
    }

    private UUID findParty(String email) {
        List<UUID> parties = jdbc.query("SELECT party_id FROM person WHERE lower(email)=lower(?)", (rs, n) -> rs.getObject(1, UUID.class), email);
        if (parties.isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identity account not found");
        return parties.get(0);
    }

    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private record StockRestore(UUID productId, int quantity) {}
    private record ProductRow(UUID id, String name, BigDecimal price) {}
    private record OrderHead(UUID id, String status, String currency, BigDecimal total) {}
}


