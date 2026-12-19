package io.github.mpsk.orderservice.domain.model;

import java.time.ZonedDateTime;

/**
 * Domain model for transactional inbox entries.
 * <p>
 * Represents a message received from an external system with a unique
 * (consumerId, messageId) constraint to make consumption idempotent.
 */
public record InboxMessage(
        Long id,
        String consumerId,
        String messageId,
        String messageType,
        String payload,
        ZonedDateTime processedAt,
        ZonedDateTime createdAt,
        String errorMessage
) {
    public InboxMessage {
        if (consumerId == null || consumerId.isBlank()) {
            throw new IllegalArgumentException("consumerId must not be blank");
        }
        if (messageId == null || messageId.isBlank()) {
            throw new IllegalArgumentException("messageId must not be blank");
        }
        if (messageType == null || messageType.isBlank()) {
            throw new IllegalArgumentException("messageType must not be blank");
        }
        if (payload == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("createdAt must not be null");
        }
    }

    public boolean isProcessed() {
        return processedAt != null;
    }
}
