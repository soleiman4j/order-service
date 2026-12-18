package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.domain.exception.OrderDomainException;
import io.github.mpsk.orderservice.domain.model.Order;
import io.github.mpsk.orderservice.domain.model.OrderStatus;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.OrderPersistenceException;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;

public class OrderRowMapper implements RowMapper<Order> {
    @Override
    public Order mapRow(ResultSet rs, int rowNum) throws SQLException {
        try {
            return Order.reconstituteWithoutItems(
                    rs.getLong("ID"),
                    rs.getLong("CUSTOMER_ID"),
                    OrderStatus.valueOf(rs.getString("STATUS")),
                    rs.getBigDecimal("TOTAL_AMOUNT"),
                    rs.getObject("CREATED_AT", OffsetDateTime.class).toInstant(),
                    rs.getObject("LAST_MODIFIED_AT", OffsetDateTime.class).toInstant()
            );
        } catch (OrderDomainException ex) {
            throw new OrderPersistenceException(
                    "Failed to reconstruct Order from database row",
                    ex
            );
        }
    }
}