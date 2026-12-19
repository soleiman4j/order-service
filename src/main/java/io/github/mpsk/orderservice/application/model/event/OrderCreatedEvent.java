package io.github.mpsk.orderservice.application.model.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Event recorded into the outbox when an order is accepted. It is published
 * asynchronously after the creating transaction commits.
 */
public record OrderCreatedEvent(
        Long orderId,
        Long customerId,
        BigDecimal totalAmount,
        Instant createdAt,
        List<OrderItem> items
) {
    public record OrderItem(Long productId, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }
}
