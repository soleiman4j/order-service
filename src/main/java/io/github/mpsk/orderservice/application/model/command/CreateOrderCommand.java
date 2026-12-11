package io.github.mpsk.orderservice.application.model.command;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderCommand (
    Long customerId,
    BigDecimal totalAmount,
    UUID idempotencyKey
){
}
