package com.shopforge.messaging;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Asynchronous side effects (emails, analytics...). RabbitMQ is at-least-once, so we de-duplicate by eventId. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventConsumer {
    private final StringRedisTemplate redis;

    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void onOrderEvent(OrderEvent e) {
        String dedupeKey = "event:" + e.eventId();
        if (Boolean.TRUE.equals(redis.hasKey(dedupeKey))) {
            log.info("Duplicate event {} ignored", e.eventId());
            return;
        }
        // Replace with a real email/SMS/analytics call. Throwing here triggers retries, then the dead-letter queue.
        log.info("[notification] {} -> order {} (user {}, total {})", e.type(), e.orderId(), e.userId(), e.total());
        redis.opsForValue().set(dedupeKey, "1", Duration.ofDays(1));
    }
}
