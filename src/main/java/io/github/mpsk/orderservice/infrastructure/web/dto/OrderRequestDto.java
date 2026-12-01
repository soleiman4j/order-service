package io.github.mpsk.orderservice.infrastructure.web.dto;

import java.math.BigDecimal;

public record OrderRequestDto(Long customerId, BigDecimal totalAmount) {
}
