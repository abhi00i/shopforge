package com.shopforge.payment;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.UUID;

public final class PaymentDtos {
    private PaymentDtos() {}

    public record PayRequest(@NotBlank String paymentToken) {}

    public record PaymentResponse(UUID id, UUID orderId, BigDecimal amount, PaymentStatus status, String providerRef) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(p.getId(), p.getOrderId(), p.getAmount(), p.getStatus(), p.getProviderRef());
        }
    }

    public record WebhookPayload(String providerRef, PaymentStatus status) {}
}
