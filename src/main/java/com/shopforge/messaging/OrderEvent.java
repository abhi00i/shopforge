package com.shopforge.messaging;

import com.shopforge.order.PurchaseOrder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Domain event. Routing key = type, e.g. "order.created", "order.paid", "order.cancelled". */
public record OrderEvent(UUID eventId, String type, UUID orderId, UUID userId, BigDecimal total, Instant occurredAt) {
    public static OrderEvent of(String type, PurchaseOrder o) {
        return new OrderEvent(UUID.randomUUID(), type, o.getId(), o.getUserId(), o.getTotal(), Instant.now());
    }
}
