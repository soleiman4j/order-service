package io.github.mpsk.orderservice.application.service.inbox;

import io.github.mpsk.orderservice.application.exception.ApplicationException;
import io.github.mpsk.orderservice.application.exception.InboxMessageInProgressException;
import io.github.mpsk.orderservice.application.port.out.InboxRepository;
import io.github.mpsk.orderservice.domain.model.InboxMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Function;

/**
 * Processes incoming messages idempotently using the transactional inbox
 * pattern.
 * <p>
 * Recording the message, executing the business handler, writing any outbox
 * response and marking the inbox record processed all happen inside one local
 * transaction. A duplicate message that was already processed is acknowledged
 * without re-executing the handler.
 */
@Service
public class InboxProcessingService {

    private final InboxRepository inboxRepository;

    public InboxProcessingService(InboxRepository inboxRepository) {
        this.inboxRepository = inboxRepository;
    }

    /**
     * Processes a message with the given handler.
     *
     * @return the handler result when the message was processed for the first
     *         time; {@link Optional#empty()} when a duplicate of an already
     *         processed message was detected
     */
    @Transactional
    public <T> Optional<T> process(
            String consumerId,
            String messageId,
            String messageType,
            String payload,
            Function<InboxMessage, T> handler) {

        boolean recorded = inboxRepository.tryRecord(
                consumerId, messageId, messageType, payload);

        if (!recorded) {
            InboxMessage existing = inboxRepository.find(consumerId, messageId)
                    .orElseThrow(() -> new ApplicationException(
                            "Inbox record reported duplicate but not found",
                            "INBOX_RECORD_NOT_FOUND"));
            if (existing.isProcessed()) {
                return Optional.empty();
            }
            throw new InboxMessageInProgressException(
                    "Inbox message is currently being processed: " + messageId);
        }

        InboxMessage inboxMessage = inboxRepository.find(consumerId, messageId)
                .orElseThrow(() -> new ApplicationException(
                        "Inbox record not found after insert",
                        "INBOX_RECORD_NOT_FOUND"));

        T result = handler.apply(inboxMessage);
        inboxRepository.markProcessed(inboxMessage.id());
        return Optional.ofNullable(result);
    }
}
