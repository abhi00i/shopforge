package com.shopforge.payment;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Port to an external payment provider. Implement this for Razorpay / Stripe / etc.
 * (pass idempotencyKey to the provider so IT also de-duplicates).
 */
public interface PaymentGateway {
    record ChargeRequest(UUID orderId, BigDecimal amount, String idempotencyKey, String paymentToken) {}

    record ChargeResult(boolean success, String providerRef, String failureReason) {}

    ChargeResult charge(ChargeRequest request);
}
