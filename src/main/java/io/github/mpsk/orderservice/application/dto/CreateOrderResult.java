package io.github.mpsk.orderservice.application.dto;

import io.github.mpsk.orderservice.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateOrderResult(
        Long id,
        Long customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant lastModifiedAt) {
}
