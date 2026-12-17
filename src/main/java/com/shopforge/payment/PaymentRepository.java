package com.shopforge.payment;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByOrderIdAndIdempotencyKey(UUID orderId, String idempotencyKey);
    Optional<Payment> findByProviderRef(String providerRef);
}
