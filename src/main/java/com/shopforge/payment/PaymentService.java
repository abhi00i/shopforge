package com.shopforge.payment;

import com.shopforge.common.ApiException;
import com.shopforge.common.Idempotency;
import com.shopforge.messaging.OrderEvent;
import com.shopforge.order.OrderRepository;
import com.shopforge.order.OrderStatus;
import com.shopforge.order.PurchaseOrder;
import com.shopforge.payment.PaymentDtos.PaymentResponse;
import com.shopforge.payment.PaymentGateway.ChargeRequest;
import com.shopforge.payment.PaymentGateway.ChargeResult;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final ApplicationEventPublisher events;

    /**
     * Pay for an order exactly once per Idempotency-Key.
     * The order row is locked (FOR UPDATE) first, so two concurrent requests with the same key run one after
     * the other and the second simply returns the first result - the customer is never charged twice.
     * Trade-off: the gateway call happens inside the DB transaction (simple + safe for a demo);
     * at high scale you would split it into "reserve -> charge -> confirm" steps.
     */
    @Transactional
    public PaymentResponse pay(UUID userId, UUID orderId, String rawKey, String paymentToken) {
        String key = Idempotency.requireKey(rawKey);
        PurchaseOrder order = orders.findByIdForUpdate(orderId)
                .filter(o -> o.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Order not found"));

        var existing = payments.findByOrderIdAndIdempotencyKey(orderId, key);
        if (existing.isPresent()) return PaymentResponse.from(existing.get());

        if (order.getStatus() != OrderStatus.PENDING) {
            throw ApiException.conflict("Order is " + order.getStatus() + ", cannot be paid");
        }

        ChargeResult result = gateway.charge(new ChargeRequest(orderId, order.getTotal(), key, paymentToken));

        Payment p = new Payment();
        p.setOrderId(orderId);
        p.setAmount(order.getTotal());
        p.setIdempotencyKey(key);
        p.setProviderRef(result.providerRef());
        p.setStatus(result.success() ? PaymentStatus.SUCCEEDED : PaymentStatus.FAILED);
        payments.save(p);

        if (result.success()) {
            order.setStatus(OrderStatus.PAID);
            events.publishEvent(OrderEvent.of("order.paid", order));
        }
        return PaymentResponse.from(p);
    }

    /** Provider -> us. Idempotent: replaying the same webhook changes nothing. */
    @Transactional
    public void applyWebhook(String providerRef, PaymentStatus newStatus) {
        if (providerRef == null || newStatus == null) throw ApiException.badRequest("providerRef and status are required");
        Payment p = payments.findByProviderRef(providerRef).orElseThrow(() -> ApiException.notFound("Unknown payment"));
        PurchaseOrder order = orders.findByIdForUpdate(p.getOrderId()).orElseThrow();
        if (p.getStatus() == PaymentStatus.SUCCEEDED || p.getStatus() == newStatus) return; // already final/same
        p.setStatus(newStatus);
        if (newStatus == PaymentStatus.SUCCEEDED && order.getStatus() == OrderStatus.PENDING) {
            order.setStatus(OrderStatus.PAID);
            events.publishEvent(OrderEvent.of("order.paid", order));
        }
    }
}
