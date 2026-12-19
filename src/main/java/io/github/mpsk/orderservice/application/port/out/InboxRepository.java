package io.github.mpsk.orderservice.application.port.out;

import io.github.mpsk.orderservice.domain.model.InboxMessage;

import java.util.Optional;

/**
 * Outbound port for transactional inbox persistence.
 */
public interface InboxRepository {

    /**
     * Attempts to record an incoming message. Returns {@code true} when the
     * message was recorded for the first time, {@code false} when a message
     * with the same (consumerId, messageId) already exists.
     */
    boolean tryRecord(String consumerId, String messageId, String messageType, String payload);

    Optional<InboxMessage> find(String consumerId, String messageId);

    void markProcessed(Long id);

    void markError(Long id, String errorMessage);
}
