package io.github.mpsk.orderservice.application.port.out;

import io.github.mpsk.orderservice.domain.model.OutboxMessage;

/**
 * Outbound port for publishing outbox messages to an external message broker.
 */
public interface MessagePublisher {

    /**
     * Publishes a single message. A successful return means the broker has
     * acknowledged the message. Any exception means publishing failed and the
     * outbox record must be retried.
     */
    void publish(OutboxMessage message);
}
