package com.shopforge;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopforge.cart.CartDtos.AddItemRequest;
import com.shopforge.cart.CartService;
import com.shopforge.common.ApiException;
import com.shopforge.inventory.InventoryService;
import com.shopforge.order.OrderResponse;
import com.shopforge.order.OrderService;
import com.shopforge.product.ProductDtos.ProductRequest;
import com.shopforge.product.ProductService;
import com.shopforge.user.Role;
import com.shopforge.user.User;
import com.shopforge.user.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Proves the two hardest guarantees: no overselling, and idempotent checkout under concurrency. */
class CheckoutConcurrencyIT extends IntegrationTestBase {
    @Autowired ProductService products;
    @Autowired InventoryService inventory;
    @Autowired CartService carts;
    @Autowired OrderService orders;
    @Autowired UserRepository users;

    private UUID newUser(String prefix) {
        User u = new User();
        u.setEmail(prefix + "-" + UUID.randomUUID() + "@test.local");
        u.setPasswordHash("not-a-real-hash");
        u.setFullName("Test Buyer");
        u.setRole(Role.USER);
        return users.save(u).getId();
    }

    @Test
    void twentyBuyersFightForFiveUnits_neverOversells() throws Exception {
        var product = products.create(new ProductRequest("LIMITED-" + UUID.randomUUID(), "Limited item", null,
                new BigDecimal("10.00"), 5));
        int buyers = 20;
        List<UUID> userIds = new ArrayList<>();
        for (int i = 0; i < buyers; i++) {
            UUID id = newUser("buyer");
            carts.addItem(id, new AddItemRequest(product.id(), 1));
            userIds.add(id);
        }

        ExecutorService pool = Executors.newFixedThreadPool(buyers);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (UUID id : userIds) {
            results.add(pool.submit(() -> {
                go.await();
                try {
                    orders.checkout(id, "key-" + id);
                    return true;
                } catch (ApiException e) {
                    return false; // "Insufficient stock"
                }
            }));
        }
        go.countDown();
        long succeeded = 0;
        for (var f : results) if (f.get(60, TimeUnit.SECONDS)) succeeded++;
        pool.shutdown();

        assertThat(succeeded).isEqualTo(5);
        assertThat(inventory.available(product.id())).isZero();
    }

    @Test
    void sameIdempotencyKeySentConcurrently_createsExactlyOneOrder() throws Exception {
        var product = products.create(new ProductRequest("IDEM-" + UUID.randomUUID(), "Widget", null,
                new BigDecimal("25.00"), 10));
        UUID userId = newUser("idem");
        carts.addItem(userId, new AddItemRequest(product.id(), 2));

        int attempts = 6;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<OrderResponse>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            results.add(pool.submit(() -> {
                go.await();
                return orders.checkout(userId, "same-key-123");
            }));
        }
        go.countDown();
        List<UUID> orderIds = new ArrayList<>();
        for (var f : results) orderIds.add(f.get(60, TimeUnit.SECONDS).id());
        pool.shutdown();

        assertThat(orderIds.stream().distinct().count()).isEqualTo(1);
        assertThat(inventory.available(product.id())).isEqualTo(8); // stock reduced once, not six times
    }
}
