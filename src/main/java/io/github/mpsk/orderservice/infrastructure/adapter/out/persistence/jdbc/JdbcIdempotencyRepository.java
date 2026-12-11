package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.application.exception.IdempotencyCompletionException;
import io.github.mpsk.orderservice.application.exception.IdempotencyKeyAlreadyExistsException;
import io.github.mpsk.orderservice.application.port.out.IdempotencyRepository;
import io.github.mpsk.orderservice.domain.idempotency.model.IdempotencyRecord;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.converter.UuidConverter;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.IdempotencyPersistenceException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JdbcIdempotencyRepository implements IdempotencyRepository {
    private static final String IDEMPOTENCY_UNIQUE_CONSTRAINT = "UK_ORDERS_CUSTOMER_IDEMPOTENCY";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void reserve(Long customerId, UUID idempotencyKey, RequestHash requestHash) {
        String sql = """
                INSERT INTO IDEMPOTENCY(
                CUSTOMER_ID,
                IDEMPOTENCY_KEY,
                REQUEST_HASH
                )
                VALUES (?, ?, ?)
                """;
        try {
            int rowsInserted = jdbcTemplate.update(
                    sql,
                    customerId,
                    UuidConverter.toBytes(idempotencyKey),
                    requestHash.value()
            );

            if (rowsInserted != 1) {
                throw new IdempotencyPersistenceException(
                        "Failed to reserve idempotency record"
                );
            }

        } catch (DuplicateKeyException ex) {
            if (isIdempotencyUniqueConstraintViolation(ex)) {
                throw new IdempotencyKeyAlreadyExistsException(
                        "Idempotency key already exists for this customer",
                        ex
                );
            }

            throw new IdempotencyPersistenceException(
                    "Database error while reserving idempotency record",
                    ex
            );

        } catch (DataAccessException ex) {
            throw new IdempotencyPersistenceException(
                    "Database error while reserving idempotency record",
                    ex
            );
        }
    }

    @Override
    public Optional<IdempotencyRecord> find(
            Long customerId,
            UUID idempotencyKey) {

        try {
            return Optional.of(
                    jdbcTemplate.queryForObject(
                            """
                                    SELECT CUSTOMER_ID, IDEMPOTENCY_KEY, REQUEST_HASH,
                                           ORDER_ID, RESPONSE_SNAPSHOT, CREATED_AT
                                    FROM IDEMPOTENCY
                                    WHERE CUSTOMER_ID = ?
                                      AND IDEMPOTENCY_KEY = ?
                                    """,
                            new IdempotencyRowMapper(),
                            customerId,
                            UuidConverter.toBytes(idempotencyKey)
                    )
            );

        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();

        } catch (DataAccessException ex) {
            throw new IdempotencyPersistenceException(
                    "Failed to find idempotency record", ex
            );
        }
    }

    @Override
    public void complete(
            Long customerId,
            UUID idempotencyKey,
            Long orderId,
            String responseSnapshot
    ) {
        if (orderId == null) {
            throw new IllegalArgumentException(
                    "orderId must not be null"
            );
        }
        if (orderId <= 0) {
            throw new IllegalArgumentException(
                    "orderId must be positive"
            );
        }
        if (responseSnapshot == null) {
            throw new IllegalArgumentException(
                    "responseSnapshot must not be null"
            );
        }
        if (responseSnapshot.isBlank()) {
            throw new IllegalArgumentException(
                    "responseSnapshot must not be blank"
            );
        }
        String sql = """
                UPDATE IDEMPOTENCY
                SET ORDER_ID = ?,
                    RESPONSE_SNAPSHOT = ?
                WHERE CUSTOMER_ID = ?
                  AND IDEMPOTENCY_KEY = ?
                  AND ORDER_ID IS NULL
                  AND RESPONSE_SNAPSHOT IS NULL
                """;

        try {
            int rowsUpdated = jdbcTemplate.update(
                    sql,
                    orderId,
                    responseSnapshot,
                    customerId,
                    UuidConverter.toBytes(idempotencyKey)
            );

            if (rowsUpdated != 1) {
                throw new IdempotencyCompletionException(
                        "Idempotency record could not be completed"
                );
            }

        } catch (DataAccessException ex) {
            throw new IdempotencyPersistenceException(
                    "Database error while completing idempotency record",
                    ex
            );
        }
    }

    private boolean isIdempotencyUniqueConstraintViolation(Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (!(current instanceof SQLException sqlException)) {
                continue;
            }

            for (SQLException sql = sqlException;
                 sql != null;
                 sql = sql.getNextException()) {

                String message = sql.getMessage();

                if (sql.getErrorCode() == 1
                        && message != null
                        && message.toUpperCase(Locale.ROOT)
                        .contains(IDEMPOTENCY_UNIQUE_CONSTRAINT)) {
                    return true;
                }
            }
        }

        return false;
    }
}
