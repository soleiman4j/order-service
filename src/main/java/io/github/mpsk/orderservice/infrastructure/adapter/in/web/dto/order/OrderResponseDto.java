package io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order;

import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.domain.model.Order;
import io.github.mpsk.orderservice.domain.model.OrderItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponseDto(Long id, Long customerId, OrderStatusDto status, BigDecimal totalAmount, Instant createdAt,
                               Instant lastModifiedAt, List<OrderItemResponseDto> items) {
    public static OrderResponseDto from(Order order) {
        return new OrderResponseDto(order.id(),
                order.customerId(),
                OrderStatusDto.valueOf(order.status().name()),
                order.totalAmount(),
                order.createdAt(),
                order.lastModifiedAt(),
                order.items().stream()
                        .map(OrderItemResponseDto::from)
                        .toList());
    }

    public static OrderResponseDto from(CreateOrderResult result) {
        return new OrderResponseDto(result.id(),
                result.customerId(),
                OrderStatusDto.valueOf(result.status().name()),
                result.totalAmount(),
                result.createdAt(),
                result.lastModifiedAt(),
                result.items() != null ? result.items().stream()
                        .map(OrderItemResponseDto::from)
                        .toList() : List.of());
    }

    public record OrderItemResponseDto(Long productId, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        public static OrderItemResponseDto from(OrderItem item) {
            return new OrderItemResponseDto(
                    item.productId(),
                    item.quantity(),
                    item.unitPrice(),
                    item.lineTotal()
            );
        }

        public static OrderItemResponseDto from(CreateOrderResult.OrderItemResult item) {
            return new OrderItemResponseDto(
                    item.productId(),
                    item.quantity(),
                    item.unitPrice(),
                    item.lineTotal()
            );
        }
    }
}