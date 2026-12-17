package com.shopforge.payment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopforge.common.ApiException;
import com.shopforge.payment.PaymentDtos.*;
import com.shopforge.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Payments")
public class PaymentController {
    private final PaymentService payments;
    private final WebhookSigner signer;
    private final ObjectMapper mapper;

    @Operation(summary = "Pay an order. Token 'tok_fail' simulates a decline; any other token succeeds (mock gateway).")
    @PostMapping("/orders/{orderId}/pay")
    public PaymentResponse pay(@AuthenticationPrincipal AuthUser u, @PathVariable UUID orderId,
                               @RequestHeader(value = "Idempotency-Key", required = false) String key,
                               @Valid @RequestBody PayRequest r) {
        return payments.pay(u.id(), orderId, key, r.paymentToken());
    }

    @Operation(summary = "Provider callback. Requires X-Signature = hex HMAC-SHA256 of the raw body.")
    @PostMapping("/payments/webhook")
    public ResponseEntity<Void> webhook(@RequestHeader(value = "X-Signature", required = false) String signature,
                                        @RequestBody String rawBody) {
        if (!signer.isValid(rawBody, signature)) throw ApiException.unauthorized("Invalid signature");
        try {
            WebhookPayload payload = mapper.readValue(rawBody, WebhookPayload.class);
            payments.applyWebhook(payload.providerRef(), payload.status());
        } catch (JsonProcessingException e) {
            throw ApiException.badRequest("Malformed webhook body");
        }
        return ResponseEntity.ok().build();
    }
}
