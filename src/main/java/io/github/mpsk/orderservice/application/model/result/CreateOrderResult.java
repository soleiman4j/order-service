package io.github.mpsk.orderservice.application.model.result;

import io.github.mpsk.orderservice.domain.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CreateOrderResult(
        Long id,
        Long customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant lastModifiedAt,
        List<OrderItemResult> items) {
    
    public record OrderItemResult(Long productId, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }
}
