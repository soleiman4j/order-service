package io.github.mpsk.orderservice.application.port.out;

import io.github.mpsk.orderservice.domain.model.OutboxMessage;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port for transactional outbox persistence.
 */
public interface OutboxRepository {

    OutboxMessage save(OutboxMessage message);

    Optional<OutboxMessage> findById(Long id);

    /**
     * Atomically claims a batch of due messages for the given owner by leasing
     * them until {@code now + lease}. Must be executed inside a local
     * transaction. Uses row locks with SKIP LOCKED so multiple instances can
     * process different batches concurrently.
     */
    List<OutboxMessage> claimPending(int limit, String owner, Duration lease);

    void markPublished(Long id);

    void markRetry(Long id, String errorMessage, int retryCount, ZonedDateTime nextRetryAt);

    void markFailed(Long id, String errorMessage);

    void markDeadLetter(Long id, String errorMessage);

    /**
     * Reclaims messages whose lease has expired (LOCKED_UNTIL < now) but were
     * not published. Resets them to PENDING/RETRYING so they can be picked up
     * by another worker. Returns count of reclaimed messages.
     */
    int reclaimExpiredLeases();

    long countByStatus(OutboxMessage.OutboxStatus status);

    List<OutboxMessage> findAll();
}
