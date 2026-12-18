package io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record OrderRequestDto(
    @NotNull Long customerId,
    @NotNull @Size(min = 1) List<@Valid OrderItemDto> items
) {
    public record OrderItemDto(
        @NotNull Long productId,
        @NotNull @Positive Integer quantity,
        @NotNull @Positive BigDecimal unitPrice
    ) {
    }
}
