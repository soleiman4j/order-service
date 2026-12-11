package io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order;

import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.domain.model.Order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponseDto(Long id, Long customerId, OrderStatusDto status, BigDecimal totalAmount, Instant createdAt,
                               Instant lastModifiedAt) {
    public static OrderResponseDto from(Order order) {
        return new OrderResponseDto(order.getId(),
                order.getCustomerId(),
                OrderStatusDto.valueOf(order.getStatus().name()),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getLastModifiedAt());
    }

    public static OrderResponseDto from(CreateOrderResult result) {
        return new OrderResponseDto(result.id(),
                result.customerId(),
                OrderStatusDto.valueOf(result.status().name()),
                result.totalAmount(),
                result.createdAt(),
                result.lastModifiedAt());
    }
}
