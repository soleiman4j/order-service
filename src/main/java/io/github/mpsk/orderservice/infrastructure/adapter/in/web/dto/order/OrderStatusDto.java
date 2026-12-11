package io.github.mpsk.orderservice.infrastructure.adapter.in.web.dto.order;

public enum OrderStatusDto {
    PENDING,
    RESERVING,
    PAYING,
    FINALIZING,
    CONFIRMED,
    COMPENSATING,
    CANCELLED,
    REQUIRES_REVIEW
}