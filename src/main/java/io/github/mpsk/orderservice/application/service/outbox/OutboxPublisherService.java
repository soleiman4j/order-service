package io.github.mpsk.orderservice.application.service.outbox;

import io.github.mpsk.orderservice.application.model.config.OutboxPublisherSettings;
import io.github.mpsk.orderservice.application.port.out.MessagePublisher;
import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.List;

/**
 * Publishes pending outbox records outside of the business transaction.
 * <p>
 * A batch of due records is atomically claimed with a short lease, then each
 * message is published to the broker without holding a database transaction.
 * Successful publications are marked PUBLISHED; failures are scheduled for
 * retry with exponential backoff until the retry budget is exhausted.
 */
@Service
public class OutboxPublisherService {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherService.class);

    private final OutboxRepository outboxRepository;
    private final MessagePublisher messagePublisher;
    private final OutboxPublisherSettings settings;

    public OutboxPublisherService(
            OutboxRepository outboxRepository,
            MessagePublisher messagePublisher,
            OutboxPublisherSettings settings) {
        this.outboxRepository = outboxRepository;
        this.messagePublisher = messagePublisher;
        this.settings = settings;
    }

    /**
     * Claims and publishes one batch of due outbox messages.
     *
     * @return number of messages published successfully in this run
     */
    public int publishPendingBatch() {
        List<OutboxMessage> claimed = outboxRepository.claimPending(
                settings.batchSize(),
                settings.ownerId(),
                settings.leaseDuration());

        int published = 0;
        for (OutboxMessage message : claimed) {
            if (publishSingle(message)) {
                published++;
            }
        }
        return published;
    }

    private boolean publishSingle(OutboxMessage message) {
        // Crash recovery: if published_at is already set, the message was published
        // but the process crashed before markPublished was called.
        // Treat as already published and just finalize.
        if (message.publishedAt() != null) {
            log.warn("Crash recovery: outbox message id={} messageId={} already published (publishedAt={}), finalizing",
                    message.id(), message.messageId(), message.publishedAt());
            outboxRepository.markPublished(message.id());
            return true;
        }

        try {
            messagePublisher.publish(message);
            outboxRepository.markPublished(message.id());
            log.info("Published outbox message id={} messageId={} type={} topic={}",
                    message.id(), message.messageId(), message.messageType(), message.topic());
            return true;
        } catch (RuntimeException ex) {
            handleFailure(message, ex);
            return false;
        }
    }

    private void handleFailure(OutboxMessage message, RuntimeException ex) {
        int attempts = message.retryCount() + 1;
        String error = truncate(ex.getMessage(), 1000);

        if (attempts > settings.maxRetries()) {
            // Dead letter: max retries exhausted, move to DEAD_LETTER for manual intervention
            outboxRepository.markDeadLetter(message.id(), error);
            log.error("Outbox message id={} messageId={} exceeded max retries ({}), moved to DEAD_LETTER",
                    message.id(), message.messageId(), settings.maxRetries(), ex);
            return;
        }

        long delaySeconds = settings.backoffSeconds(attempts);
        ZonedDateTime nextRetryAt = ZonedDateTime.now().plusSeconds(delaySeconds);
        outboxRepository.markRetry(message.id(), error, attempts, nextRetryAt);
        log.warn("Outbox message id={} messageId={} publish failed (attempt {}), retry after {}s",
                message.id(), message.messageId(), attempts, delaySeconds, ex);
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
