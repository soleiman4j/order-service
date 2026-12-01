package io.github.mpsk.orderservice.infrastructure.persistence.jdbc;

import io.github.mpsk.orderservice.domain.Order;
import io.github.mpsk.orderservice.domain.OrderStatus;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

public class OrderRowMapper implements RowMapper<Order> {
    @Override
    public Order mapRow(ResultSet rs, int rowNum) throws SQLException {

        return Order.reconstitute(
                rs.getLong("ID"),
                rs.getLong("CUSTOMER_ID"),
                OrderStatus.valueOf(rs.getString("STATUS")),
                rs.getBigDecimal("TOTAL_AMOUNT"),
                rs.getObject("CREATED_AT", OffsetDateTime.class).toInstant(),
                rs.getObject("LAST_MODIFIED_AT", OffsetDateTime.class).toInstant()
        );
    }
}
