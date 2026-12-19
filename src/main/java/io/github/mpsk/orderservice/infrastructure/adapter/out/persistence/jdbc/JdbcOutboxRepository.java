package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.PersistenceException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcOutboxRepository implements OutboxRepository {

    private static final String SELECT_COLUMNS = """
            SELECT ID, MESSAGE_ID, MESSAGE_TYPE, TOPIC, PAYLOAD, STATUS,
                   CREATED_AT, UPDATED_AT, PUBLISHED_AT, ERROR_MESSAGE,
                   RETRY_COUNT, NEXT_RETRY_AT, LOCKED_BY, LOCKED_UNTIL
            FROM OUTBOX
            """;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public OutboxMessage save(OutboxMessage message) {
        if (message.id() != null) {
            throw new IllegalArgumentException("Outbox message has already been persisted");
        }
        String sql = """
                INSERT INTO OUTBOX (
                    MESSAGE_ID, MESSAGE_TYPE, TOPIC, PAYLOAD, STATUS,
                    CREATED_AT, UPDATED_AT, RETRY_COUNT
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, new String[]{"ID"});
                ps.setString(1, message.messageId());
                ps.setString(2, message.messageType());
                ps.setString(3, message.topic());
                ps.setString(4, message.payload());
                ps.setString(5, message.status().name());
                ps.setObject(6, toOffsetDateTime(message.createdAt()));
                ps.setObject(7, toOffsetDateTime(message.updatedAt()));
                ps.setInt(8, message.retryCount());
                return ps;
            }, keyHolder);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to insert outbox message", ex);
        }

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new PersistenceException("Failed to retrieve generated outbox ID");
        }

        return new OutboxMessage(
                generatedId.longValue(),
                message.messageId(),
                message.messageType(),
                message.topic(),
                message.payload(),
                message.status(),
                message.createdAt(),
                message.updatedAt(),
                message.publishedAt(),
                message.errorMessage(),
                message.retryCount(),
                message.nextRetryAt(),
                message.lockedBy(),
                message.lockedUntil()
        );
    }

    @Override
    public Optional<OutboxMessage> findById(Long id) {
        try {
            OutboxMessage message = jdbcTemplate.queryForObject(
                    SELECT_COLUMNS + " WHERE ID = ?",
                    new OutboxRowMapper(),
                    id);
            return Optional.ofNullable(message);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to find outbox message", ex);
        }
    }

    @Override
    @Transactional
    public List<OutboxMessage> claimPending(int limit, String owner, Duration lease) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        String sql = SELECT_COLUMNS + """
                WHERE STATUS IN ('PENDING', 'RETRYING')
                  AND (NEXT_RETRY_AT IS NULL OR NEXT_RETRY_AT <= SYSTIMESTAMP)
                  AND (LOCKED_UNTIL IS NULL OR LOCKED_UNTIL <= SYSTIMESTAMP)
                ORDER BY CREATED_AT
                FETCH FIRST ? ROWS ONLY
                FOR UPDATE SKIP LOCKED
                """;
        try {
            List<OutboxMessage> candidates = jdbcTemplate.query(
                    sql,
                    new OutboxRowMapper(),
                    limit);

            if (candidates.isEmpty()) {
                return List.of();
            }

            ZonedDateTime leaseUntil = ZonedDateTime.now(ZoneOffset.UTC).plus(lease);
            String updateSql = """
                    UPDATE OUTBOX
                    SET LOCKED_BY = ?,
                        LOCKED_UNTIL = ?,
                        UPDATED_AT = SYSTIMESTAMP
                    WHERE ID = ?
                    """;

            for (OutboxMessage candidate : candidates) {
                jdbcTemplate.update(
                        updateSql,
                        owner,
                        toOffsetDateTime(leaseUntil),
                        candidate.id());
            }

            return candidates.stream()
                    .map(candidate -> new OutboxMessage(
                            candidate.id(),
                            candidate.messageId(),
                            candidate.messageType(),
                            candidate.topic(),
                            candidate.payload(),
                            candidate.status(),
                            candidate.createdAt(),
                            candidate.updatedAt(),
                            candidate.publishedAt(),
                            candidate.errorMessage(),
                            candidate.retryCount(),
                            candidate.nextRetryAt(),
                            owner,
                            leaseUntil))
                    .toList();
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to claim pending outbox messages", ex);
        }
    }

    @Override
    public void markPublished(Long id) {
        String sql = """
                UPDATE OUTBOX
                SET STATUS = 'PUBLISHED',
                    PUBLISHED_AT = SYSTIMESTAMP,
                    UPDATED_AT = SYSTIMESTAMP,
                    ERROR_MESSAGE = NULL,
                    NEXT_RETRY_AT = NULL,
                    LOCKED_BY = NULL,
                    LOCKED_UNTIL = NULL
                WHERE ID = ?
                """;
        try {
            jdbcTemplate.update(sql, id);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to mark outbox message published", ex);
        }
    }

    @Override
    public void markRetry(Long id, String errorMessage, int retryCount, ZonedDateTime nextRetryAt) {
        String sql = """
                UPDATE OUTBOX
                SET STATUS = 'RETRYING',
                    RETRY_COUNT = ?,
                    ERROR_MESSAGE = ?,
                    NEXT_RETRY_AT = ?,
                    UPDATED_AT = SYSTIMESTAMP,
                    LOCKED_BY = NULL,
                    LOCKED_UNTIL = NULL
                WHERE ID = ?
                """;
        try {
            jdbcTemplate.update(
                    sql,
                    retryCount,
                    errorMessage,
                    toOffsetDateTime(nextRetryAt),
                    id);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to mark outbox message for retry", ex);
        }
    }

    @Override
    public void markFailed(Long id, String errorMessage) {
        String sql = """
                UPDATE OUTBOX
                SET STATUS = 'FAILED',
                    ERROR_MESSAGE = ?,
                    UPDATED_AT = SYSTIMESTAMP,
                    NEXT_RETRY_AT = NULL,
                    LOCKED_BY = NULL,
                    LOCKED_UNTIL = NULL
                WHERE ID = ?
                """;
        try {
            jdbcTemplate.update(sql, errorMessage, id);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to mark outbox message failed", ex);
        }
    }

    @Override
    public void markDeadLetter(Long id, String errorMessage) {
        String sql = """
                UPDATE OUTBOX
                SET STATUS = 'DEAD_LETTER',
                    ERROR_MESSAGE = ?,
                    UPDATED_AT = SYSTIMESTAMP,
                    NEXT_RETRY_AT = NULL,
                    LOCKED_BY = NULL,
                    LOCKED_UNTIL = NULL
                WHERE ID = ?
                """;
        try {
            jdbcTemplate.update(sql, errorMessage, id);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to mark outbox message as dead letter", ex);
        }
    }

    @Override
    public int reclaimExpiredLeases() {
        String sql = """
                UPDATE OUTBOX
                SET STATUS = CASE
                        WHEN STATUS = 'RETRYING' THEN 'RETRYING'
                        ELSE 'PENDING'
                    END,
                    LOCKED_BY = NULL,
                    LOCKED_UNTIL = NULL,
                    UPDATED_AT = SYSTIMESTAMP
                WHERE LOCKED_UNTIL IS NOT NULL
                  AND LOCKED_UNTIL < SYSTIMESTAMP
                  AND STATUS NOT IN ('PUBLISHED', 'FAILED', 'DEAD_LETTER')
                """;
        try {
            return jdbcTemplate.update(sql);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to reclaim expired outbox leases", ex);
        }
    }

    @Override
    public List<OutboxMessage> findAll() {
        try {
            return jdbcTemplate.query(SELECT_COLUMNS, new OutboxRowMapper());
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to find all outbox messages", ex);
        }
    }

    @Override
    public long countByStatus(OutboxMessage.OutboxStatus status) {
        String sql = "SELECT COUNT(*) FROM OUTBOX WHERE STATUS = ?";
        try {
            Long count = jdbcTemplate.queryForObject(sql, Long.class, status.name());
            return count == null ? 0L : count;
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to count outbox messages", ex);
        }
    }

    private static OffsetDateTime toOffsetDateTime(ZonedDateTime value) {
        return value == null
                ? null
                : value.withZoneSameInstant(ZoneOffset.UTC).toOffsetDateTime();
    }
}
