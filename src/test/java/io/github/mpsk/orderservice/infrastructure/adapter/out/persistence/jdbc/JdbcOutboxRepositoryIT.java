package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class JdbcOutboxRepositoryIT {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JdbcOutboxRepository repository;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM OUTBOX");
    }

    @Test
    void shouldSaveAndFindOutboxMessage() {
        OutboxMessage message = OutboxMessage.createPending("TestType", "test.topic", "{\"key\":\"val\"}", ZonedDateTime.now());

        OutboxMessage saved = repository.save(message);

        assertNotNull(saved.id());
        assertEquals(message.messageId(), saved.messageId());

        Optional<OutboxMessage> found = repository.findById(saved.id());
        assertTrue(found.isPresent());
        assertEquals("TestType", found.get().messageType());
        assertEquals("test.topic", found.get().topic());
        assertEquals("{\"key\":\"val\"}", found.get().payload());
        assertEquals(OutboxMessage.OutboxStatus.PENDING, found.get().status());
    }

    @Test
    void shouldClaimPendingMessages() {
        repository.save(OutboxMessage.createPending("T1", "topic", "p1", ZonedDateTime.now()));
        repository.save(OutboxMessage.createPending("T2", "topic", "p2", ZonedDateTime.now()));

        List<OutboxMessage> claimed = repository.claimPending(10, "owner-1", Duration.ofMinutes(5));

        assertEquals(2, claimed.size());
        assertEquals("owner-1", claimed.get(0).lockedBy());
        assertNotNull(claimed.get(0).lockedUntil());
    }

    @Test
    void shouldNotClaimLockedMessages() {
        OutboxMessage message = OutboxMessage.createPending("T1", "topic", "p1", ZonedDateTime.now());
        repository.save(message);

        repository.claimPending(10, "owner-1", Duration.ofMinutes(5));
        List<OutboxMessage> secondClaim = repository.claimPending(10, "owner-2", Duration.ofMinutes(5));

        assertTrue(secondClaim.isEmpty());
    }

    @Test
    void shouldMarkAsPublished() {
        OutboxMessage saved = repository.save(OutboxMessage.createPending("T1", "topic", "p1", ZonedDateTime.now()));

        repository.markPublished(saved.id());

        OutboxMessage found = repository.findById(saved.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.PUBLISHED, found.status());
        assertNotNull(found.publishedAt());
        assertNull(found.lockedBy());
    }

    @Test
    void shouldMarkForRetry() {
        OutboxMessage saved = repository.save(OutboxMessage.createPending("T1", "topic", "p1", ZonedDateTime.now()));
        ZonedDateTime nextRetry = ZonedDateTime.now().plusHours(1);

        repository.markRetry(saved.id(), "error msg", 1, nextRetry);

        OutboxMessage found = repository.findById(saved.id()).orElseThrow();
        assertEquals(OutboxMessage.OutboxStatus.RETRYING, found.status());
        assertEquals(1, found.retryCount());
        assertEquals("error msg", found.errorMessage());
        assertNotNull(found.nextRetryAt());
    }
}
