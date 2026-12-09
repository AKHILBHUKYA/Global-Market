package com.globalcommerce.order;

import com.globalcommerce.order.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
class OrderServiceCartTest {
    @Test
    void rejectsCartQuantityAboveLockedAvailableStock() {
        UUID partyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        String email = "buyer@example.com";
        class StockCheckingJdbcTemplate extends JdbcTemplate {
            boolean cartWriteAttempted;

            @Override
            @SuppressWarnings("unchecked")
            public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
                if (sql.startsWith("SELECT party_id FROM person")) return (List<T>) List.of(partyId);
                throw new AssertionError("Unexpected row query: " + sql);
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T> T query(String sql, ResultSetExtractor<T> extractor, Object... args) {
                if (sql.startsWith("SELECT stock_quantity FROM product")) return (T) Integer.valueOf(3);
                throw new AssertionError("Unexpected result query: " + sql);
            }

            @Override
            public <T> T queryForObject(String sql, Class<T> type, Object... args) {
                if (sql.startsWith("SELECT party_id FROM party")) return type.cast(partyId);
                throw new AssertionError("Unexpected object query: " + sql);
            }

            @Override
            public int update(String sql, Object... args) {
                cartWriteAttempted = true;
                throw new AssertionError("Cart write must not happen after stock validation fails");
            }
        }
        StockCheckingJdbcTemplate jdbc = new StockCheckingJdbcTemplate();
        OrderService service = new OrderService(jdbc);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.putCartItem(email, productId, 4));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        org.junit.jupiter.api.Assertions.assertFalse(jdbc.cartWriteAttempted);
    }
}
