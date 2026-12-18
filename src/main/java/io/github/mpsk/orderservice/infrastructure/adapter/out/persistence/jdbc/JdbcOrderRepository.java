package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.jdbc;

import io.github.mpsk.orderservice.application.port.out.OrderRepository;
import io.github.mpsk.orderservice.domain.model.Order;
import io.github.mpsk.orderservice.domain.model.OrderItem;
import io.github.mpsk.orderservice.domain.model.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JdbcOrderRepository implements OrderRepository {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Optional<Order> findById(Long id) {
        try {
            Order order = jdbcTemplate.queryForObject(
                    """
                            SELECT ID,
                                   CUSTOMER_ID,
                                   STATUS,
                                   TOTAL_AMOUNT,
                                   CREATED_AT,
                                   LAST_MODIFIED_AT
                                   FROM orders WHERE id = ?
                            """,
                    new OrderRowMapper(),
                    id
            );

            if (order == null) {
                return Optional.empty();
            }

            List<OrderItem> items = loadOrderItems(order.id());
            return Optional.of(Order.reconstitute(
                    order.id(),
                    order.customerId(),
                    order.status(),
                    order.totalAmount(),
                    order.createdAt(),
                    order.lastModifiedAt(),
                    items
            ));
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    @Override
    public Order saveOrder(Order order) {
        validateToSave(order);

        String sql = """
            INSERT INTO ORDERS (
                CUSTOMER_ID,
                STATUS,
                TOTAL_AMOUNT,
                CREATED_AT,
                LAST_MODIFIED_AT
            )
            VALUES (?, ?, ?, ?, ?)
            """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    new String[]{"ID"}
            );

            ps.setLong(1, order.customerId());
            ps.setString(2, order.status().name());
            ps.setBigDecimal(3, order.totalAmount());

            ps.setObject(4, toDatabaseTime(order.createdAt()));
            ps.setObject(5, toDatabaseTime(order.lastModifiedAt()));

            return ps;

        }, keyHolder);

        Number generatedId = keyHolder.getKey();

        if (generatedId == null) {
            throw new DataRetrievalFailureException(
                    "Failed to retrieve generated order ID"
            );
        }

        Order orderWithId = order.assignId(generatedId.longValue());

        saveOrderItems(orderWithId);

        return orderWithId;
    }

    private void saveOrderItems(Order order) {
        String sql = """
            INSERT INTO ORDER_ITEMS (
                ORDER_ID,
                PRODUCT_ID,
                QUANTITY,
                UNIT_PRICE,
                LINE_TOTAL,
                CREATED_AT
            )
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        for (OrderItem item : order.items()) {
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        sql,
                        new String[]{"ID"}
                );

                ps.setLong(1, order.id());
                ps.setLong(2, item.productId());
                ps.setInt(3, item.quantity());
                ps.setBigDecimal(4, item.unitPrice());
                ps.setBigDecimal(5, item.lineTotal());
                ps.setObject(6, toDatabaseTime(item.createdAt()));

                return ps;

            }, keyHolder);

            Number generatedId = keyHolder.getKey();
            // Note: OrderItem is immutable, we don't assign ID back to it
            // The ID is only needed for the database record
        }
    }

    private List<OrderItem> loadOrderItems(Long orderId) {
        String sql = """
            SELECT ID, ORDER_ID, PRODUCT_ID, QUANTITY, UNIT_PRICE, LINE_TOTAL, CREATED_AT
            FROM ORDER_ITEMS
            WHERE ORDER_ID = ?
            ORDER BY ID
            """;

        return jdbcTemplate.query(sql, new OrderItemRowMapper(), orderId);
    }

    private static void validateToSave(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order must not be null");
        }

        if (order.id() != null) {
            throw new IllegalArgumentException(
                    "Order has already been persisted"
            );
        }

        if (!(order.status() instanceof OrderStatus.Pending)) {
            throw new IllegalArgumentException(
                    "New order must have PENDING status"
            );
        }

        if (order.items() == null || order.items().isEmpty()) {
            throw new IllegalArgumentException("Order must have at least one item");
        }
    }

    private OffsetDateTime toDatabaseTime(Instant instant) {
        return instant
                .truncatedTo(ChronoUnit.MICROS)
                .atOffset(ZoneOffset.UTC);
    }

    private static class OrderItemRowMapper implements RowMapper<OrderItem> {
        @Override
        public OrderItem mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new OrderItem(
                    rs.getLong("ID"),
                    rs.getLong("PRODUCT_ID"),
                    rs.getInt("QUANTITY"),
                    rs.getBigDecimal("UNIT_PRICE"),
                    rs.getBigDecimal("LINE_TOTAL"),
                    rs.getObject("CREATED_AT", OffsetDateTime.class).toInstant()
            );
        }
    }
}