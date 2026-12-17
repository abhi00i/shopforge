package com.shopforge.order;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Background job: cancel unpaid orders and give the stock back. Safe to run on several instances (row locks). */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpiryJob {
    private final OrderRepository orders;
    private final OrderService orderService;

    @Value("${app.orders.expiry-minutes}")
    private long expiryMinutes;

    @Scheduled(fixedDelayString = "PT1M", initialDelayString = "PT1M")
    public void expireUnpaidOrders() {
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(expiryMinutes));
        for (var id : orders.findIdsByStatusAndCreatedAtBefore(OrderStatus.PENDING, cutoff)) {
            try {
                orderService.expire(id);
                log.info("Expired unpaid order {}", id);
            } catch (Exception e) {
                log.warn("Could not expire order {}: {}", id, e.getMessage());
            }
        }
    }
}
