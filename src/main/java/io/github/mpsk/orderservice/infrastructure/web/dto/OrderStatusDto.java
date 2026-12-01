package io.github.mpsk.orderservice.infrastructure.web.dto;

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