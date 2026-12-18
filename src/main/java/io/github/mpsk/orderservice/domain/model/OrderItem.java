package io.github.mpsk.orderservice.domain.model;

import io.github.mpsk.orderservice.domain.exception.OrderDomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public record OrderItem(
        Long id,
        Long productId,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        Instant createdAt
) {
    public OrderItem(Long productId, Integer quantity, BigDecimal unitPrice, Clock clock) {
        this(
                null,
                validateProductId(productId),
                validateQuantity(quantity),
                validateAndNormalizeUnitPrice(unitPrice),
                validateAndNormalizeUnitPrice(unitPrice).multiply(BigDecimal.valueOf(validateQuantity(quantity))),
                normalizeTimestamp(Instant.now(clock))
        );
    }

    public OrderItem {
        if (id != null) {
            validateId(id);
        }
        if (createdAt == null) {
            throw new OrderDomainException("createdAt must not be null");
        }
        if (lineTotal == null) {
            throw new OrderDomainException("lineTotal must not be null");
        }
        BigDecimal expected = unitPrice.multiply(BigDecimal.valueOf(quantity));
        if (lineTotal.compareTo(expected) != 0) {
            throw new OrderDomainException("lineTotal must equal unitPrice * quantity");
        }
    }

    public OrderItem assignId(Long id) {
        validateId(id);
        return new OrderItem(id, productId, quantity, unitPrice, lineTotal, createdAt);
    }

    private static Long validateProductId(Long productId) {
        if (productId == null) {
            throw new OrderDomainException("productId must not be null");
        }
        if (productId <= 0L) {
            throw new OrderDomainException("productId must be positive");
        }
        return productId;
    }

    private static Integer validateQuantity(Integer quantity) {
        if (quantity == null) {
            throw new OrderDomainException("quantity must not be null");
        }
        if (quantity <= 0) {
            throw new OrderDomainException("quantity must be positive");
        }
        return quantity;
    }

    private static BigDecimal validateAndNormalizeUnitPrice(BigDecimal unitPrice) {
        if (unitPrice == null) {
            throw new OrderDomainException("unitPrice must not be null");
        }
        if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new OrderDomainException("unitPrice must be positive");
        }
        BigDecimal normalized;
        try {
            normalized = unitPrice.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new OrderDomainException("unitPrice must have at most two decimal places");
        }
        if (normalized.precision() > 12) {
            throw new OrderDomainException("unitPrice exceeds NUMBER(12,2) precision");
        }
        return normalized;
    }

    private static void validateId(Long id) {
        if (id == null) {
            throw new OrderDomainException("OrderItem id must not be null");
        }
        if (id <= 0L) {
            throw new OrderDomainException("OrderItem id must be positive");
        }
    }

    private static Instant normalizeTimestamp(Instant instant) {
        return instant.truncatedTo(ChronoUnit.MICROS);
    }
}