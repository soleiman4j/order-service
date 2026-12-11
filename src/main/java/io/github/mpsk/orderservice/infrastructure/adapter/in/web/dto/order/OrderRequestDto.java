package io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order;

import java.math.BigDecimal;

public record OrderRequestDto(Long customerId, BigDecimal totalAmount) {
}
