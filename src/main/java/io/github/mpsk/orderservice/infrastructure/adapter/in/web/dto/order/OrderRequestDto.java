package io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order;

import java.math.BigDecimal;
import java.util.List;

public record OrderRequestDto(Long customerId, List<OrderItemDto> items) {
    public record OrderItemDto(Long productId, Integer quantity, BigDecimal unitPrice) {
    }
}
