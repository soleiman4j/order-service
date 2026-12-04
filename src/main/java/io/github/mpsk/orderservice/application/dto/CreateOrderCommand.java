package io.github.mpsk.orderservice.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateOrderCommand (
    Long customerId,
    BigDecimal totalAmount,
    UUID idempotencyKey
){

}
