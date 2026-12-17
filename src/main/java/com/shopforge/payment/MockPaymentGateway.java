package com.shopforge.payment;

import java.util.UUID;
import org.springframework.stereotype.Component;

/** Fake provider for development/tests: token "tok_fail" is declined, anything else succeeds. */
@Component
public class MockPaymentGateway implements PaymentGateway {
    @Override
    public ChargeResult charge(ChargeRequest r) {
        if ("tok_fail".equals(r.paymentToken())) {
            return new ChargeResult(false, null, "Card declined (mock)");
        }
        return new ChargeResult(true, "mock_" + UUID.randomUUID(), null);
    }
}
