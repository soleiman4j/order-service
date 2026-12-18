package io.github.mpsk.orderservice.domain.model;

import io.github.mpsk.orderservice.domain.exception.OrderDomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record Order(
        Long id,
        Long customerId,
        OrderStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant lastModifiedAt,
        List<OrderItem> items
) {
    public Order(Long customerId, List<OrderItem> items, Clock clock) {
        this(
                null,
                validateCustomerId(customerId),
                new OrderStatus.Pending(),
                calculateTotalAmount(validateItems(items)),
                normalizeTimestamp(Instant.now(clock)),
                normalizeTimestamp(Instant.now(clock)),
                List.copyOf(validateItems(items))
        );
    }

    public Order {
        if (id != null) {
            validateId(id);
        }
        if (customerId == null) {
            throw new OrderDomainException("customerId must not be null");
        }
        if (customerId <= 0L) {
            throw new OrderDomainException("customerId must be positive");
        }
        if (status == null) {
            throw new OrderDomainException("Target status must not be null");
        }
        if (createdAt == null || lastModifiedAt == null) {
            throw new OrderDomainException("Order timestamps must not be null");
        }
        if (items == null || items.isEmpty()) {
            throw new OrderDomainException("Order must have at least one item");
        }
        for (OrderItem item : items) {
            if (item == null) {
                throw new OrderDomainException("Order item must not be null");
            }
        }
        Instant normalizedCreatedAt = normalizeTimestamp(createdAt);
        Instant normalizedLastModifiedAt = normalizeTimestamp(lastModifiedAt);
        if (normalizedLastModifiedAt.isBefore(normalizedCreatedAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before createdAt");
        }
        if (totalAmount == null) {
            throw new OrderDomainException("totalAmount must not be null");
        }
        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new OrderDomainException("totalAmount must be positive");
        }
        BigDecimal normalizedTotalAmount;
        try {
            normalizedTotalAmount = totalAmount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new OrderDomainException("totalAmount must have at most two decimal places");
        }
        if (normalizedTotalAmount.precision() > 12) {
            throw new OrderDomainException("totalAmount exceeds NUMBER(12,2) precision");
        }
    }

    public static Order reconstitute(Long id, Long customerId, OrderStatus status, BigDecimal totalAmount,
                                     Instant createdAt, Instant lastModifiedAt, List<OrderItem> items) {
        return new Order(id, customerId, status, totalAmount, createdAt, lastModifiedAt, items);
    }

    public static Order reconstituteWithoutItems(Long id, Long customerId, OrderStatus status, BigDecimal totalAmount,
                                                 Instant createdAt, Instant lastModifiedAt) {
        return new Order(id, customerId, status, totalAmount, createdAt, lastModifiedAt, List.of());
    }

    public Order changeStatus(OrderStatus status, Instant lastModifiedAt) {
        if (status == null) {
            throw new OrderDomainException("Target status must not be null");
        }
        if (lastModifiedAt == null) {
            throw new OrderDomainException("lastModifiedAt must not be null");
        }
        Instant normalizedLastModifiedAt = normalizeTimestamp(lastModifiedAt);
        validateTransition(this.status, status);
        validateLastModifiedAt(normalizedLastModifiedAt);
        return new Order(
                id,
                customerId,
                status,
                totalAmount,
                createdAt,
                normalizedLastModifiedAt,
                items
        );
    }

    public Order assignId(Long id) {
        if (this.id != null) {
            throw new OrderDomainException("Order id has already been assigned");
        }
        validateId(id);
        return new Order(
                id,
                customerId,
                status,
                totalAmount,
                createdAt,
                lastModifiedAt,
                items
        );
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    private static void validateTransition(OrderStatus from, OrderStatus to) {
        boolean valid = switch (from) {
            case OrderStatus.Pending _ -> to instanceof OrderStatus.Reserving;
            case OrderStatus.Reserving _ -> to instanceof OrderStatus.Paying
                    || to instanceof OrderStatus.Cancelled
                    || to instanceof OrderStatus.RequiresReview;
            case OrderStatus.Paying _ -> to instanceof OrderStatus.Finalizing
                    || to instanceof OrderStatus.Compensating
                    || to instanceof OrderStatus.RequiresReview;
            case OrderStatus.Finalizing _ -> to instanceof OrderStatus.Confirmed
                    || to instanceof OrderStatus.Compensating
                    || to instanceof OrderStatus.RequiresReview;
            case OrderStatus.Compensating _ -> to instanceof OrderStatus.Cancelled
                    || to instanceof OrderStatus.RequiresReview;
            case OrderStatus.Confirmed _, OrderStatus.Cancelled _, OrderStatus.RequiresReview _ -> false;
            default -> false;
        };
        if (!valid) {
            throw new OrderDomainException("Invalid status transition from " + from + " to " + to);
        }
    }

    private void validateLastModifiedAt(Instant lastModifiedAt) {
        if (lastModifiedAt.isBefore(this.createdAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before createdAt");
        }
        if (lastModifiedAt.isBefore(this.lastModifiedAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before the current lastModifiedAt");
        }
    }

    private static Long validateCustomerId(Long customerId) {
        if (customerId == null) {
            throw new OrderDomainException("customerId must not be null");
        }
        if (customerId <= 0L) {
            throw new OrderDomainException("customerId must be positive");
        }
        return customerId;
    }

    private static List<OrderItem> validateItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            throw new OrderDomainException("Order must have at least one item");
        }
        for (OrderItem item : items) {
            if (item == null) {
                throw new OrderDomainException("Order item must not be null");
            }
        }
        return items;
    }

    private static BigDecimal calculateTotalAmount(List<OrderItem> items) {
        return items.stream()
                .map(OrderItem::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void validateId(Long id) {
        if (id == null) {
            throw new OrderDomainException("Order id must not be null");
        }
        if (id <= 0L) {
            throw new OrderDomainException("Order id must be positive");
        }
    }

    private static Instant normalizeTimestamp(Instant instant) {
        return instant.truncatedTo(ChronoUnit.MICROS);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Order order)) return false;
        return Objects.equals(id, order.id)
                && Objects.equals(customerId, order.customerId)
                && Objects.equals(status, order.status)
                && Objects.equals(totalAmount, order.totalAmount)
                && Objects.equals(createdAt, order.createdAt)
                && Objects.equals(lastModifiedAt, order.lastModifiedAt)
                && Objects.equals(items, order.items);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, customerId, status, totalAmount, createdAt, lastModifiedAt, items);
    }
}