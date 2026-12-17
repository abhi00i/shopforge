package com.shopforge;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

/** End-to-end REST test: register -> login -> RBAC -> cart -> idempotent checkout -> pay -> stock. */
class ApiFlowIT extends IntegrationTestBase {
    @Autowired TestRestTemplate rest;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private ResponseEntity<Map> call(HttpMethod method, String url, String token, Object body, String... headers) {
        HttpHeaders h = new HttpHeaders();
        if (token != null) h.setBearerAuth(token);
        for (int i = 0; i + 1 < headers.length; i += 2) h.set(headers[i], headers[i + 1]);
        return rest.exchange(url, method, new HttpEntity<>(body, h), Map.class);
    }

    private String login(String email, String password) {
        var res = call(HttpMethod.POST, "/api/auth/login", null, Map.of("email", email, "password", password));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) res.getBody().get("accessToken");
    }

    @Test
    void fullShoppingFlow() {
        String admin = login(ADMIN_EMAIL, ADMIN_PASSWORD);

        var created = call(HttpMethod.POST, "/api/products", admin,
                Map.of("sku", "KB-1", "name", "Keyboard", "price", 49.99, "initialStock", 10));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String productId = (String) created.getBody().get("id");

        var reg = call(HttpMethod.POST, "/api/auth/register", null,
                Map.of("email", "shopper@test.local", "password", "password123", "fullName", "Shopper"));
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String user = login("shopper@test.local", "password123");

        // role based access control
        assertThat(call(HttpMethod.POST, "/api/products", user,
                Map.of("sku", "X", "name", "X", "price", 1, "initialStock", 1)).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/cart", null, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET, "/api/products/" + productId, null, null).getStatusCode()).isEqualTo(HttpStatus.OK);

        // cart + idempotent checkout
        call(HttpMethod.POST, "/api/cart/items", user, Map.of("productId", productId, "quantity", 2));
        var o1 = call(HttpMethod.POST, "/api/orders", user, null, "Idempotency-Key", "order-key-1");
        var o2 = call(HttpMethod.POST, "/api/orders", user, null, "Idempotency-Key", "order-key-1");
        assertThat(o1.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(o2.getBody().get("id")).isEqualTo(o1.getBody().get("id"));
        assertThat(call(HttpMethod.POST, "/api/orders", user, null).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        String orderId = (String) o1.getBody().get("id");

        // payment: declined, then retried with a new key, then replay of the same key
        var failed = call(HttpMethod.POST, "/api/orders/" + orderId + "/pay", user,
                Map.of("paymentToken", "tok_fail"), "Idempotency-Key", "pay-1");
        assertThat(failed.getBody().get("status")).isEqualTo("FAILED");
        var ok = call(HttpMethod.POST, "/api/orders/" + orderId + "/pay", user,
                Map.of("paymentToken", "tok_ok"), "Idempotency-Key", "pay-2");
        assertThat(ok.getBody().get("status")).isEqualTo("SUCCEEDED");
        var replay = call(HttpMethod.POST, "/api/orders/" + orderId + "/pay", user,
                Map.of("paymentToken", "tok_ok"), "Idempotency-Key", "pay-2");
        assertThat(replay.getBody().get("id")).isEqualTo(ok.getBody().get("id"));

        assertThat(call(HttpMethod.GET, "/api/orders/" + orderId, user, null).getBody().get("status")).isEqualTo("PAID");
        assertThat(call(HttpMethod.GET, "/api/inventory/" + productId, user, null).getBody().get("quantity")).isEqualTo(8);
    }
}
