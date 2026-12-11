package io.github.mpsk.orderservice.domain.model;

public enum OrderStatus {
    PENDING, RESERVING, PAYING, FINALIZING, CONFIRMED, COMPENSATING, CANCELLED, REQUIRES_REVIEW
}
