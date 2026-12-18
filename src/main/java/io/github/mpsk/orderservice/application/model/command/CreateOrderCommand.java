package io.github.mpsk.orderservice.application.model.command;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CreateOrderCommand (
    @NotNull Long customerId,
    @NotNull @Size(min = 1) List<@Valid OrderItemCommand> items,
    @NotNull UUID idempotencyKey
) {
    public record OrderItemCommand(
        @NotNull Long productId,
        @NotNull @Positive Integer quantity,
        @NotNull @Positive BigDecimal unitPrice
    ) {
    }
}
