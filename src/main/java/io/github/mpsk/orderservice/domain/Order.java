package io.github.mpsk.orderservice.domain;

import io.github.mpsk.orderservice.exception.OrderDomainException;
import io.github.mpsk.orderservice.exception.RequestHashCalculatorException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class Order {
    private Long id;
    private final Long customerId;
    private OrderStatus status;
    private final BigDecimal totalAmount;
    private final Instant createdAt;
    private Instant lastModifiedAt;

    public Order(Long customerId, BigDecimal totalAmount, Clock clock) {
        if (clock == null) {
            throw new OrderDomainException("clock must not be null");
        }
        validateCustomerId(customerId);
        this.customerId = customerId;
        this.totalAmount = validateAndNormalizeTotalAmount(totalAmount);
        this.status = OrderStatus.PENDING;
        Instant now = normalizeTimestamp(Instant.now(clock));
        this.createdAt = now;
        this.lastModifiedAt = now;
    }


    public static Order reconstitute(Long id, Long customerId, OrderStatus status, BigDecimal totalAmount, Instant createdAt, Instant lastModifiedAt) {
        return new Order(id, customerId, status, totalAmount, createdAt, lastModifiedAt);
    }

    private Order(Long id, Long customerId, OrderStatus status, BigDecimal totalAmount, Instant createdAt, Instant lastModifiedAt) {
        validateId(id);
        validateCustomerId(customerId);
        if (status == null) {
            throw new OrderDomainException("Target status must not be null");
        }
        if (createdAt == null || lastModifiedAt == null) {
            throw new OrderDomainException("Order timestamps must not be null");
        }

        Instant normalizedCreatedAt = normalizeTimestamp(createdAt);
        Instant normalizedLastModifiedAt = normalizeTimestamp(lastModifiedAt);
        if (normalizedLastModifiedAt.isBefore(normalizedCreatedAt)) {
            throw new OrderDomainException(
                    "lastModifiedAt must not be before createdAt"
            );
        }
        this.id = id;
        this.customerId = customerId;
        this.totalAmount = validateAndNormalizeTotalAmount(totalAmount);
        this.status = status;
        this.createdAt = normalizedCreatedAt;
        this.lastModifiedAt = normalizedLastModifiedAt;
    }

    public void changeStatus(OrderStatus status, Instant lastModifiedAt) {
        validateStatus(status);
        if (lastModifiedAt == null) {
            throw new OrderDomainException("lastModifiedAt must not be null");
        }
        Instant normalizeLastModifiedAt = normalizeTimestamp(lastModifiedAt);
        validateLastModifiedAt(normalizeLastModifiedAt);
        this.status = status;
        this.lastModifiedAt = normalizeLastModifiedAt;
    }

    public Long getId() {
        return id;
    }

    public void assignId(Long id) {
        if (this.id != null) {
            throw new OrderDomainException("Order id has already been assigned");
        }
        validateId(id);
        this.id = id;
    }

    private void validateId(Long id) {
        if (id == null) {
            throw new OrderDomainException("Order id must not be null");
        }
        if (id <= 0L) {
            throw new OrderDomainException("Order id must be positive");
        }
    }

    public Long getCustomerId() {
        return customerId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastModifiedAt() {
        return lastModifiedAt;
    }

    private BigDecimal validateAndNormalizeTotalAmount(BigDecimal totalAmount) {
        if (totalAmount == null) {
            throw new RequestHashCalculatorException("totalAmount must not be null");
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

        return normalizedTotalAmount;
    }

    private void validateCustomerId(Long customerId) {
        if (customerId == null) {
            throw new OrderDomainException("customerId must not be null");
        }
        if (customerId <= 0L) {
            throw new OrderDomainException("customerId must be positive");
        }
    }

    private void validateStatus(OrderStatus targetStatus) {
        if (targetStatus == null) {
            throw new OrderDomainException("Target status must not be null");
        }

        switch (this.status) {
            case PENDING -> {
                if (targetStatus != OrderStatus.RESERVING) {
                    throw invalidTransition(targetStatus);
                }
            }

            case RESERVING -> {
                switch (targetStatus) {
                    case PAYING, CANCELLED, REQUIRES_REVIEW -> {
                    }
                    default -> throw invalidTransition(targetStatus);
                }
            }

            case PAYING -> {
                switch (targetStatus) {
                    case FINALIZING, COMPENSATING, REQUIRES_REVIEW -> {
                    }
                    default -> throw invalidTransition(targetStatus);
                }
            }

            case FINALIZING -> {
                switch (targetStatus) {
                    case CONFIRMED, COMPENSATING, REQUIRES_REVIEW -> {
                    }
                    default -> throw invalidTransition(targetStatus);
                }
            }

            case COMPENSATING -> {
                switch (targetStatus) {
                    case CANCELLED, REQUIRES_REVIEW -> {
                    }
                    default -> throw invalidTransition(targetStatus);
                }
            }

            default -> throw invalidTransition(targetStatus);
        }
    }

    private OrderDomainException invalidTransition(OrderStatus targetStatus) {
        return new OrderDomainException(
                "Invalid status transition from " + this.status + " to " + targetStatus
        );
    }

    private void validateLastModifiedAt(Instant lastModifiedAt) {
        if (lastModifiedAt.isBefore(this.createdAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before createdAt");
        }
        if (lastModifiedAt.isBefore(this.lastModifiedAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before the current lastModifiedAt");
        }
    }

    private static Instant normalizeTimestamp(Instant instant) {
        return instant.truncatedTo(ChronoUnit.MICROS);
    }
}
