package com.shopforge.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Publishes ONLY after the DB transaction commits, so consumers never see an order that was rolled back.
 * Known gap (see README "Next steps"): if the broker is down at that moment the event is lost;
 * the production fix is the transactional outbox pattern.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {
    private final RabbitTemplate rabbit;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OrderEvent event) {
        try {
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, event.type(), event);
        } catch (AmqpException e) {
            log.error("Failed to publish {} for order {}", event.type(), event.orderId(), e);
        }
    }
}
