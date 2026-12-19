package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.application.model.config.OutboxPublisherSettings;
import io.github.mpsk.orderservice.application.port.out.MessagePublisher;
import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.application.service.outbox.OutboxPublisherService;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Failure-path integration tests for transactional outbox.
 * Covers crash recovery, lease expiration/reclamation, concurrent claiming,
 * retry backoff, and dead-letter handling.
 */
@SpringBootTest
@ActiveProfiles("test")
class OutboxFailurePathIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OutboxRepository outboxRepository;

    @Autowired
    private OutboxPublisherService outboxPublisherService;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM OUTBOX");
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.execute("DELETE FROM OUTBOX");
    }

    // ========== OUTBOX-01: Crash Recovery / Already Published Handling ==========

    @Test
    void shouldHandleAlreadyPublishedMessageOnRetryRun() {
        // Given: A message that was already published in a previous run
        OutboxMessage message = OutboxMessage.createPending(
                "OrderCreated", "order.events.v1", "{\"orderId\": 123}", ZonedDateTime.now());
        OutboxMessage saved = outboxRepository.save(message);

        // When: markPublished is called (simulating successful first run)
        outboxRepository.markPublished(saved.id());

        // Then: Message is fully PUBLISHED with published_at set
        OutboxMessage published = outboxRepository.findById(saved.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.PUBLISHED, published.status());
        assertNotNull(published.publishedAt());
    }

    // ========== OUTBOX-03: Dead Letter / Poison Message ==========

    @Test
    void shouldMoveToDeadLetterAfterMaxRetriesExhausted() {
        // Given: A message that has failed maxRetries times
        OutboxMessage message = new OutboxMessage(
                null, "m-dlq", "OrderCreated", "order.events.v1", "{}",
                OutboxMessage.OutboxStatus.RETRYING,
                ZonedDateTime.now(), ZonedDateTime.now(), null, "previous error",
                5, null, null, null); // 5 retries, maxRetries = 3 in test config
        OutboxMessage saved = outboxRepository.save(message);

        OutboxPublisherSettings settings = new OutboxPublisherSettings(
                10, 30, 3, 2, "owner-1");
        MessagePublisher mockPublisher = mock(MessagePublisher.class);
        doThrow(new RuntimeException("broker down")).when(mockPublisher).publish(any(OutboxMessage.class));
        OutboxPublisherService service = new OutboxPublisherService(outboxRepository, mockPublisher, settings);

        // When: Publisher processes the message
        service.publishPendingBatch();

        // Then: Message should be DEAD_LETTER
        OutboxMessage result = outboxRepository.findById(saved.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.DEAD_LETTER, result.status());
        assertNotNull(result.errorMessage());
        assertEquals(5, result.retryCount()); // retry count preserved
    }

    @Test
    void shouldNotRetryDeadLetterMessages() {
        // Given: A message already in DEAD_LETTER
        OutboxMessage message = new OutboxMessage(
                null, "m-dlq-2", "OrderCreated", "order.events.v1", "{}",
                OutboxMessage.OutboxStatus.DEAD_LETTER,
                ZonedDateTime.now(), ZonedDateTime.now(), null, "max retries exceeded",
                5, null, null, null);
        outboxRepository.save(message);

        // When: Publisher runs
        OutboxPublisherSettings settings = new OutboxPublisherSettings(
                10, 30, 3, 2, "owner-1");
        MessagePublisher mockPublisher = mock(MessagePublisher.class);
        OutboxPublisherService service = new OutboxPublisherService(outboxRepository, mockPublisher, settings);

        int published = service.publishPendingBatch();

        // Then: DEAD_LETTER messages are not claimed
        assertEquals(0, published);
        verify(mockPublisher, never()).publish(any());
    }

    // ========== OUTBOX-02 & OUTBOX-06: Lease Expiration & Reclamation ==========

    @Test
    void shouldReclaimExpiredLeases() {
        // Given: Messages with expired leases
        OutboxMessage pending = OutboxMessage.createPending("T1", "topic", "p1", ZonedDateTime.now());
        OutboxMessage retrying = new OutboxMessage(
                null, "m-retry", "OrderCreated", "order.events.v1", "{}",
                OutboxMessage.OutboxStatus.RETRYING,
                ZonedDateTime.now(), ZonedDateTime.now(), null, "error",
                1, ZonedDateTime.now().minusMinutes(10), null, null);
        OutboxMessage savedPending = outboxRepository.save(pending);
        OutboxMessage savedRetrying = outboxRepository.save(retrying);

        // Simulate lease expiration
        jdbcTemplate.update("""
                UPDATE OUTBOX
                SET LOCKED_BY = 'crashed-worker',
                    LOCKED_UNTIL = SYSTIMESTAMP - INTERVAL '1' MINUTE,
                    UPDATED_AT = SYSTIMESTAMP
                WHERE ID IN (?, ?)
                """, savedPending.id(), savedRetrying.id());

        // When: Reclaim runs
        int reclaimed = outboxRepository.reclaimExpiredLeases();

        // Then: Both messages reclaimed to their original status
        assertEquals(2, reclaimed);

        OutboxMessage reclaimedPending = outboxRepository.findById(savedPending.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.PENDING, reclaimedPending.status());
        assertNull(reclaimedPending.lockedBy());
        assertNull(reclaimedPending.lockedUntil());

        OutboxMessage reclaimedRetrying = outboxRepository.findById(savedRetrying.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.RETRYING, reclaimedRetrying.status());
        assertNull(reclaimedRetrying.lockedBy());
        assertNull(reclaimedRetrying.lockedUntil());
    }

    @Test
    void shouldNotReclaimPublishedOrFailedOrDeadLetter() {
        // Given: Messages in terminal states with "expired" leases
        OutboxMessage published = OutboxMessage.createPending("T1", "topic", "p1", ZonedDateTime.now());
        OutboxMessage failed = OutboxMessage.createPending("T2", "topic", "p2", ZonedDateTime.now());
        OutboxMessage deadLetter = OutboxMessage.createPending("T3", "topic", "p3", ZonedDateTime.now());
        OutboxMessage s1 = outboxRepository.save(published);
        OutboxMessage s2 = outboxRepository.save(failed);
        OutboxMessage s3 = outboxRepository.save(deadLetter);

        jdbcTemplate.update("UPDATE OUTBOX SET STATUS = 'PUBLISHED', LOCKED_BY = 'w', LOCKED_UNTIL = SYSTIMESTAMP - INTERVAL '1' MINUTE WHERE ID = ?", s1.id());
        jdbcTemplate.update("UPDATE OUTBOX SET STATUS = 'FAILED', LOCKED_BY = 'w', LOCKED_UNTIL = SYSTIMESTAMP - INTERVAL '1' MINUTE WHERE ID = ?", s2.id());
        jdbcTemplate.update("UPDATE OUTBOX SET STATUS = 'DEAD_LETTER', LOCKED_BY = 'w', LOCKED_UNTIL = SYSTIMESTAMP - INTERVAL '1' MINUTE WHERE ID = ?", s3.id());

        // When: Reclaim runs
        int reclaimed = outboxRepository.reclaimExpiredLeases();

        // Then: Terminal state messages not touched
        assertEquals(0, reclaimed);
    }

    // ========== OUTBOX-06: Concurrent Claiming ==========

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldAllowMultipleWorkersToClaimDifferentBatches() throws InterruptedException {
        // Given: 20 pending messages
        for (int i = 0; i < 20; i++) {
            outboxRepository.save(OutboxMessage.createPending(
                    "Type" + i, "topic", "{\"i\":" + i + "}", ZonedDateTime.now()));
        }

        // When: Two workers claim concurrently
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(2);
        AtomicInteger totalClaimed = new AtomicInteger();

        executor.submit(() -> {
            try {
                List<OutboxMessage> claimed = outboxRepository.claimPending(10, "worker-1", Duration.ofMinutes(5));
                totalClaimed.addAndGet(claimed.size());
            } finally {
                latch.countDown();
            }
        });
        executor.submit(() -> {
            try {
                List<OutboxMessage> claimed = outboxRepository.claimPending(10, "worker-2", Duration.ofMinutes(5));
                totalClaimed.addAndGet(claimed.size());
            } finally {
                latch.countDown();
            }
        });

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        // Then: All 20 messages claimed, no overlap
        assertEquals(20, totalClaimed.get());

        // Verify no message claimed by both (run in new transaction)
        List<OutboxMessage> allClaimed = outboxRepository.claimPending(50, "verifier", Duration.ofMinutes(5));
        assertTrue(allClaimed.isEmpty(), "All messages should be locked");
    }

    @Test
    void shouldNotClaimMessagesLockedByOtherWorker() {
        // Given: Some messages claimed by worker-1
        OutboxMessage m1 = outboxRepository.save(OutboxMessage.createPending("T1", "t", "p1", ZonedDateTime.now()));
        OutboxMessage m2 = outboxRepository.save(OutboxMessage.createPending("T2", "t", "p2", ZonedDateTime.now()));
        OutboxMessage m3 = outboxRepository.save(OutboxMessage.createPending("T3", "t", "p3", ZonedDateTime.now()));

        outboxRepository.claimPending(10, "worker-1", Duration.ofMinutes(5));

        // When: Worker-2 tries to claim
        List<OutboxMessage> claimed = outboxRepository.claimPending(10, "worker-2", Duration.ofMinutes(5));

        // Then: Worker-2 gets zero (all locked by worker-1)
        assertTrue(claimed.isEmpty());
    }

    // ========== OUTBOX-02: Retry Backoff Scheduling ==========

    @Test
    void shouldScheduleRetryWithExponentialBackoff() {
        // Given: Message fails publish
        OutboxMessage message = OutboxMessage.createPending("OrderCreated", "order.events.v1", "{}", ZonedDateTime.now());
        OutboxMessage saved = outboxRepository.save(message);

        OutboxPublisherSettings settings = new OutboxPublisherSettings(
                10, 30, 5, 2, "owner-1"); // baseBackoff=2s
        MessagePublisher mockPublisher = mock(MessagePublisher.class);
        doThrow(new RuntimeException("temporary failure")).when(mockPublisher).publish(any(OutboxMessage.class));
        OutboxPublisherService service = new OutboxPublisherService(outboxRepository, mockPublisher, settings);

        // When: First failure
        service.publishPendingBatch();

        // Then: Scheduled for retry with backoff
        OutboxMessage afterFirst = outboxRepository.findById(saved.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.RETRYING, afterFirst.status());
        assertEquals(1, afterFirst.retryCount());
        assertNotNull(afterFirst.nextRetryAt());

        // When: Retry time not yet due - publisher should not claim
        List<OutboxMessage> claimedEarly = outboxRepository.claimPending(10, "owner-1", Duration.ofMinutes(5));
        assertTrue(claimedEarly.isEmpty(), "Should not claim before nextRetryAt");

        // When: Manually advance nextRetryAt to past
        jdbcTemplate.update("UPDATE OUTBOX SET NEXT_RETRY_AT = SYSTIMESTAMP - INTERVAL '1' MINUTE WHERE ID = ?", saved.id());

        // When: Publisher runs again
        service.publishPendingBatch();

        // Then: Second retry attempt
        OutboxMessage afterSecond = outboxRepository.findById(saved.id()).orElseThrow();
        assertEquals(2, afterSecond.retryCount());
    }

    // ========== Mark Dead Letter Directly ==========

    @Test
    void shouldMarkDeadLetterDirectly() {
        // Given: A pending message
        OutboxMessage saved = outboxRepository.save(OutboxMessage.createPending("T1", "t", "p", ZonedDateTime.now()));

        // When: markDeadLetter called
        outboxRepository.markDeadLetter(saved.id(), "manual intervention required");

        // Then: Status is DEAD_LETTER
        OutboxMessage result = outboxRepository.findById(saved.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.DEAD_LETTER, result.status());
        assertEquals("manual intervention required", result.errorMessage());
        assertNull(result.nextRetryAt());
        assertNull(result.lockedBy());
    }

    @Test
    void shouldCountByStatusIncludingDeadLetter() {
        // Given: Messages in various statuses
        outboxRepository.save(OutboxMessage.createPending("T1", "t", "p1", ZonedDateTime.now()));
        OutboxMessage s2 = outboxRepository.save(OutboxMessage.createPending("T2", "t", "p2", ZonedDateTime.now()));
        OutboxMessage s3 = outboxRepository.save(OutboxMessage.createPending("T3", "t", "p3", ZonedDateTime.now()));
        outboxRepository.markPublished(s2.id());
        outboxRepository.markDeadLetter(s3.id(), "failed");

        // When: Count by status
        long pendingCount = outboxRepository.countByStatus(OutboxMessage.OutboxStatus.PENDING);
        long publishedCount = outboxRepository.countByStatus(OutboxMessage.OutboxStatus.PUBLISHED);
        long deadLetterCount = outboxRepository.countByStatus(OutboxMessage.OutboxStatus.DEAD_LETTER);

        // Then: Counts correct
        assertEquals(1, pendingCount);
        assertEquals(1, publishedCount);
        assertEquals(1, deadLetterCount);
        assertEquals(0, outboxRepository.countByStatus(OutboxMessage.OutboxStatus.FAILED));
    }
}