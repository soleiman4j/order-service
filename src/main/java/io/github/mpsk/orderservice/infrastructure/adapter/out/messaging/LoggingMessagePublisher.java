package io.github.mpsk.orderservice.infrastructure.adapter.out.messaging;

import io.github.mpsk.orderservice.application.port.out.MessagePublisher;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Local development publisher that logs outbox messages instead of sending
 * them to Kafka. It marks the message as acknowledged so the outbox state
 * machine can be exercised before Kafka integration is added.
 */
@Component
public class LoggingMessagePublisher implements MessagePublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingMessagePublisher.class);

    @Override
    public void publish(OutboxMessage message) {
        log.info("Dispatching outbox message messageId={} type={} topic={} payloadLength={}",
                message.messageId(),
                message.messageType(),
                message.topic(),
                message.payload().length());
    }
}
