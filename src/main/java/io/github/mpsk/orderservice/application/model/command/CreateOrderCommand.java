package io.github.mpsk.orderservice.application.model.command;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateOrderCommand (
    Long customerId,
    List<OrderItemCommand> items,
    UUID idempotencyKey
) {
    public record OrderItemCommand(Long productId, Integer quantity, BigDecimal unitPrice) {
    }
}
