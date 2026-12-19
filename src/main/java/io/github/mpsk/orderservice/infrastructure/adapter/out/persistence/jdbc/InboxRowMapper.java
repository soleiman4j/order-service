package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.domain.model.InboxMessage;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

class InboxRowMapper implements RowMapper<InboxMessage> {

    @Override
    public InboxMessage mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new InboxMessage(
                rs.getLong("ID"),
                rs.getString("CONSUMER_ID"),
                rs.getString("MESSAGE_ID"),
                rs.getString("MESSAGE_TYPE"),
                rs.getString("PAYLOAD"),
                OutboxRowMapper.toNullableZoned(rs.getObject("PROCESSED_AT", java.time.OffsetDateTime.class)),
                OutboxRowMapper.toZoned(rs.getObject("CREATED_AT", java.time.OffsetDateTime.class)),
                rs.getString("ERROR_MESSAGE")
        );
    }
}
