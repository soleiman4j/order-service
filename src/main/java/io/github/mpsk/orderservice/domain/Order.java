package io.github.mpsk.orderservice.domain;

import io.github.mpsk.orderservice.exception.OrderDomainException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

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
        validateTotalAmount(totalAmount);
        this.totalAmount = totalAmount;
        this.status = OrderStatus.PENDING;
        Instant now = Instant.now(clock);
        this.createdAt = now;
        this.lastModifiedAt = now;
    }

    public void changeStatus(OrderStatus status, Instant lastModifiedAt) {
        validateStatus(status);
        validateLastModifiedAt(lastModifiedAt);
        this.status = status;
        this.lastModifiedAt = lastModifiedAt;
    }

    public Long getId() {
        return id;
    }

    public void assignId(Long id) {
        if (id == null) {
            throw new OrderDomainException("Order id must not be null");
        }
        if (this.id != null) {
            throw new OrderDomainException("Order id has already been assigned");
        }
        if (id <= 0L) {
            throw new OrderDomainException("Order id must be positive");
        }
        this.id = id;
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

    private void validateTotalAmount(BigDecimal totalAmount) {
        if (totalAmount == null) {
            throw new OrderDomainException("totalAmount must not be null");
        }
        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new OrderDomainException("totalAmount must be positive");
        }
        if (totalAmount.precision() - totalAmount.scale() > 10) {
            throw new OrderDomainException("totalAmount must not have more than 10 integer digits");
        }
        if (totalAmount.scale() > 2) {
            throw new OrderDomainException("totalAmount must not have more than 2 decimal places");
        }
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
        if (lastModifiedAt == null) {
            throw new OrderDomainException("lastModifiedAt must not be null");
        }
        if (lastModifiedAt.isBefore(this.createdAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before createdAt");
        }
        if (lastModifiedAt.isBefore(this.lastModifiedAt)) {
            throw new OrderDomainException("lastModifiedAt must not be before the current lastModifiedAt");
        }
    }
}
