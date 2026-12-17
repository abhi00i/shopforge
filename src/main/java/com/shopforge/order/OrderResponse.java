package com.shopforge.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID id, OrderStatus status, BigDecimal total, Instant createdAt, List<Item> items) {
    public record Item(UUID productId, String name, BigDecimal unitPrice, int quantity) {}

    /** Call inside a transaction (items are lazy). */
    public static OrderResponse from(PurchaseOrder o) {
        return new OrderResponse(o.getId(), o.getStatus(), o.getTotal(), o.getCreatedAt(),
                o.getItems().stream()
                        .map(i -> new Item(i.getProductId(), i.getProductName(), i.getUnitPrice(), i.getQuantity()))
                        .toList());
    }
}
