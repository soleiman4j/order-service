package io.github.mpsk.orderservice.infrastructure.persistence.jdbc;

import io.github.mpsk.orderservice.application.port.output.OrderRepository;
import io.github.mpsk.orderservice.domain.Order;
import io.github.mpsk.orderservice.domain.OrderStatus;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Repository
public class JdbcOrderRepository implements OrderRepository {

    private final JdbcTemplate jdbcTemplate;

    public JdbcOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Order> findById(Long id) {
        try {
            return Optional.of(
                    jdbcTemplate.queryForObject(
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
                    )
            );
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

            ps.setLong(1, order.getCustomerId());
            ps.setString(2, order.getStatus().name());
            ps.setBigDecimal(3, order.getTotalAmount());

            ps.setObject(4, toDatabaseTime(order.getCreatedAt()));
            ps.setObject(5, toDatabaseTime(order.getLastModifiedAt()));

            return ps;

        }, keyHolder);

        Number generatedId = keyHolder.getKey();

        if (generatedId == null) {
            throw new DataRetrievalFailureException(
                    "Failed to retrieve generated order ID"
            );
        }

        order.assignId(generatedId.longValue());

        return order;
    }

    private static void validateToSave(Order order) {
        if (order == null) {
            throw new IllegalArgumentException("Order must not be null");
        }

        if (order.getId() != null) {
            throw new IllegalArgumentException(
                    "Order has already been persisted"
            );
        }

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalArgumentException(
                    "New order must have PENDING status"
            );
        }
    }

    private OffsetDateTime toDatabaseTime(Instant instant) {
        return instant
                .truncatedTo(ChronoUnit.MICROS)
                .atOffset(ZoneOffset.UTC);
    }
}
