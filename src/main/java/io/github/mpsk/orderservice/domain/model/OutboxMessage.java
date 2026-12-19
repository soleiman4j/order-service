package io.github.mpsk.orderservice.domain.model;

import java.time.ZonedDateTime;
import java.util.UUID;

/**
 * Domain model for transactional outbox messages.
 * <p>
 * Represents an event that must be published to an external system after the
 * surrounding database transaction has committed. Records are inserted inside
 * the business transaction and published asynchronously by an independent
 * processor.
 */
public record OutboxMessage(
        Long id,
        String messageId,
        String messageType,
        String topic,
        String payload,
        OutboxStatus status,
        ZonedDateTime createdAt,
        ZonedDateTime updatedAt,
        ZonedDateTime publishedAt,
        String errorMessage,
        int retryCount,
        ZonedDateTime nextRetryAt,
        String lockedBy,
        ZonedDateTime lockedUntil
) {
    public enum OutboxStatus {
        PENDING,
        PUBLISHED,
        FAILED,
        RETRYING,
        SKIPPED,
        DEAD_LETTER
    }

    public OutboxMessage {
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("messageId must not be blank");
        }
        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException("messageType must not be blank");
        }
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("topic must not be blank");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
        if (status == null) {
            throw new IllegalArgumentException("status must not be null");
        }
        if (createdAt == null || updatedAt == null) {
            throw new IllegalArgumentException("timestamps must not be null");
        }
        if (retryCount < 0) {
            throw new IllegalArgumentException("retryCount must not be negative");
        }
    }

    public static OutboxMessage createPending(
            String messageType,
            String topic,
            String payload,
            ZonedDateTime now) {

        if (now == null) {
            throw new IllegalArgumentException("now must not be null");
        }
        return new OutboxMessage(
                null,
                UUID.randomUUID().toString(),
                messageType,
                topic,
                payload,
                OutboxStatus.PENDING,
                now,
                now,
                null,
                null,
                0,
                null,
                null,
                null
        );
    }

    public boolean isPending() {
        return status == OutboxStatus.PENDING;
    }

    public boolean isPublished() {
        return status == OutboxStatus.PUBLISHED;
    }

    public boolean isFailed() {
        return status == OutboxStatus.FAILED;
    }

    public OutboxMessage withPublished(ZonedDateTime publishedAt) {
        return new OutboxMessage(
                id, messageId, messageType, topic, payload,
                OutboxStatus.PUBLISHED,
                createdAt, ZonedDateTime.now(), publishedAt,
                null, retryCount, null, null, null
        );
    }
}
