package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.domain.idempotency.exception.IdempotencyDomainException;
import io.github.mpsk.orderservice.domain.idempotency.exception.RequestHashDomainException;
import io.github.mpsk.orderservice.domain.idempotency.model.IdempotencyRecord;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.converter.UuidConverter;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.IdempotencyPersistenceException;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

public class IdempotencyRowMapper implements RowMapper<IdempotencyRecord> {

    @Override
    public IdempotencyRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        try {
            long orderIdValue = rs.getLong("ORDER_ID");
            Long orderId = rs.wasNull() ? null : orderIdValue;

            OffsetDateTime createdAt =
                    rs.getObject("CREATED_AT", OffsetDateTime.class);

            if (createdAt == null) {
                throw new IdempotencyPersistenceException(
                        "CREATED_AT must not be null"
                );
            }

            return IdempotencyRecord.reconstitute(
                    rs.getLong("CUSTOMER_ID"),
                    UuidConverter.fromBytes(rs.getBytes("IDEMPOTENCY_KEY")),
                    new RequestHash(rs.getBytes("REQUEST_HASH")),
                    orderId,
                    rs.getString("RESPONSE_SNAPSHOT"),
                    createdAt.toInstant()
            );

        } catch (IdempotencyDomainException | RequestHashDomainException ex) {
            throw new IdempotencyPersistenceException(
                    "Failed to reconstruct IdempotencyRecord from database row",
                    ex
            );
        } catch (IllegalArgumentException ex) {
            throw new IdempotencyPersistenceException(
                    "Invalid IdempotencyRecord data found in database",
                    ex
            );
        }
    }
}