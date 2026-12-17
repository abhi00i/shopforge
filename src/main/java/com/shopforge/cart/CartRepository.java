package com.shopforge.cart;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CartRepository {
    public record CartLine(UUID productId, int quantity) {}

    private final JdbcTemplate jdbc;

    /** Atomic upsert: concurrent "add to cart" clicks cannot lose updates or create duplicates. */
    public void addQuantity(UUID userId, UUID productId, int qty) {
        jdbc.update("""
            insert into cart_items (user_id, product_id, quantity) values (?, ?, ?)
            on conflict (user_id, product_id)
            do update set quantity = least(cart_items.quantity + excluded.quantity, 100)
            """, userId, productId, qty);
    }

    public int setQuantity(UUID userId, UUID productId, int qty) {
        return jdbc.update("update cart_items set quantity = ? where user_id = ? and product_id = ?", qty, userId, productId);
    }

    public void remove(UUID userId, UUID productId) {
        jdbc.update("delete from cart_items where user_id = ? and product_id = ?", userId, productId);
    }

    public void clear(UUID userId) {
        jdbc.update("delete from cart_items where user_id = ?", userId);
    }

    /** Sorted by product_id: every transaction locks stock rows in the same order, which prevents deadlocks. */
    public List<CartLine> findByUser(UUID userId) {
        return jdbc.query("select product_id, quantity from cart_items where user_id = ? order by product_id",
                (rs, i) -> new CartLine(rs.getObject("product_id", UUID.class), rs.getInt("quantity")), userId);
    }
}
