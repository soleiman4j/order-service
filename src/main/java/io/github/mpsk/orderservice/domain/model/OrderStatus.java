package io.github.mpsk.orderservice.domain.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public sealed interface OrderStatus permits
        OrderStatus.Pending,
        OrderStatus.Reserving,
        OrderStatus.Paying,
        OrderStatus.Finalizing,
        OrderStatus.Confirmed,
        OrderStatus.Compensating,
        OrderStatus.Cancelled,
        OrderStatus.RequiresReview {

    record Pending() implements OrderStatus {
        @Override public String toString() { return "PENDING"; }
    }

    record Reserving() implements OrderStatus {
        @Override public String toString() { return "RESERVING"; }
    }

    record Paying() implements OrderStatus {
        @Override public String toString() { return "PAYING"; }
    }

    record Finalizing() implements OrderStatus {
        @Override public String toString() { return "FINALIZING"; }
    }

    record Confirmed() implements OrderStatus {
        @Override public String toString() { return "CONFIRMED"; }
    }

    record Compensating() implements OrderStatus {
        @Override public String toString() { return "COMPENSATING"; }
    }

    record Cancelled() implements OrderStatus {
        @Override public String toString() { return "CANCELLED"; }
    }

    record RequiresReview() implements OrderStatus {
        @Override public String toString() { return "REQUIRES_REVIEW"; }
    }

    @JsonCreator
    static OrderStatus valueOf(String name) {
        return switch (name) {
            case "PENDING" -> new Pending();
            case "RESERVING" -> new Reserving();
            case "PAYING" -> new Paying();
            case "FINALIZING" -> new Finalizing();
            case "CONFIRMED" -> new Confirmed();
            case "COMPENSATING" -> new Compensating();
            case "CANCELLED" -> new Cancelled();
            case "REQUIRES_REVIEW" -> new RequiresReview();
            default -> throw new IllegalArgumentException("Unknown status: " + name);
        };
    }

    @JsonValue
    default String name() {
        return toString();
    }
}