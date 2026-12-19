package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

class OutboxRowMapper implements RowMapper<OutboxMessage> {

    @Override
    public OutboxMessage mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new OutboxMessage(
                rs.getLong("ID"),
                rs.getString("MESSAGE_ID"),
                rs.getString("MESSAGE_TYPE"),
                rs.getString("TOPIC"),
                rs.getString("PAYLOAD"),
                OutboxMessage.OutboxStatus.valueOf(rs.getString("STATUS")),
                toZoned(rs.getObject("CREATED_AT", OffsetDateTime.class)),
                toZoned(rs.getObject("UPDATED_AT", OffsetDateTime.class)),
                toNullableZoned(rs.getObject("PUBLISHED_AT", OffsetDateTime.class)),
                rs.getString("ERROR_MESSAGE"),
                rs.getInt("RETRY_COUNT"),
                toNullableZoned(rs.getObject("NEXT_RETRY_AT", OffsetDateTime.class)),
                rs.getString("LOCKED_BY"),
                toNullableZoned(rs.getObject("LOCKED_UNTIL", OffsetDateTime.class))
        );
    }

    static ZonedDateTime toZoned(OffsetDateTime value) {
        if (value == null) {
            throw new IllegalStateException("Non-null timestamp expected");
        }
        return value.toInstant().atZone(ZoneOffset.UTC);
    }

    static ZonedDateTime toNullableZoned(OffsetDateTime value) {
        return value == null ? null : value.toInstant().atZone(ZoneOffset.UTC);
    }
}
