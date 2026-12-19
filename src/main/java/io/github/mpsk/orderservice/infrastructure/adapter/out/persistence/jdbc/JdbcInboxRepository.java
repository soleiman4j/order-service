package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.application.port.out.InboxRepository;
import io.github.mpsk.orderservice.domain.model.InboxMessage;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.PersistenceException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcInboxRepository implements InboxRepository {

    private static final String INBOX_UNIQUE_CONSTRAINT = "UQ_INBOX_CONSUMER_MESSAGE";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean tryRecord(String consumerId, String messageId, String messageType, String payload) {
        String sql = """
                INSERT INTO INBOX (CONSUMER_ID, MESSAGE_ID, MESSAGE_TYPE, PAYLOAD)
                VALUES (?, ?, ?, ?)
                """;
        try {
            int rows = jdbcTemplate.update(sql, consumerId, messageId, messageType, payload);
            return rows == 1;
        } catch (DuplicateKeyException ex) {
            if (isInboxUniqueConstraintViolation(ex)) {
                return false;
            }
            throw new PersistenceException("Failed to record inbox message", ex);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to record inbox message", ex);
        }
    }

    @Override
    public Optional<InboxMessage> find(String consumerId, String messageId) {
        String sql = """
                SELECT ID, CONSUMER_ID, MESSAGE_ID, MESSAGE_TYPE, PAYLOAD,
                       PROCESSED_AT, CREATED_AT, ERROR_MESSAGE
                FROM INBOX
                WHERE CONSUMER_ID = ?
                  AND MESSAGE_ID = ?
                """;
        try {
            InboxMessage message = jdbcTemplate.queryForObject(
                    sql, new InboxRowMapper(), consumerId, messageId);
            return Optional.ofNullable(message);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to find inbox message", ex);
        }
    }

    @Override
    public void markProcessed(Long id) {
        String sql = """
                UPDATE INBOX
                SET PROCESSED_AT = SYSTIMESTAMP
                WHERE ID = ?
                """;
        try {
            jdbcTemplate.update(sql, id);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to mark inbox message processed", ex);
        }
    }

    @Override
    public void markError(Long id, String errorMessage) {
        String sql = """
                UPDATE INBOX
                SET ERROR_MESSAGE = ?
                WHERE ID = ?
                """;
        try {
            jdbcTemplate.update(sql, errorMessage, id);
        } catch (DataAccessException ex) {
            throw new PersistenceException("Failed to record inbox error", ex);
        }
    }

    private boolean isInboxUniqueConstraintViolation(Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (!(current instanceof SQLException sqlException)) {
                continue;
            }
            for (SQLException sql = sqlException; sql != null; sql = sql.getNextException()) {
                String message = sql.getMessage();
                if (sql.getErrorCode() == 1
                        && message != null
                        && message.toUpperCase(Locale.ROOT).contains(INBOX_UNIQUE_CONSTRAINT)) {
                    return true;
                }
            }
        }
        return false;
    }
}
