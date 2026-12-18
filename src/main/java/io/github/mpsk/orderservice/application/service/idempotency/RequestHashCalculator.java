package io.github.mpsk.orderservice.application.service.idempotency;

import io.github.mpsk.orderservice.application.exception.RequestHashCalculatorException;
import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

@Component
public class RequestHashCalculator {

    private static final int FORMAT_VERSION = 2;

    public RequestHash calculate(CreateOrderCommand command) {
        if (command == null) {
            throw new RequestHashCalculatorException("CreateOrderCommand must not be null");
        }
        if (command.customerId() == null || command.customerId() <= 0) {
            throw new RequestHashCalculatorException("customerId must be positive");
        }
        if (command.items() == null || command.items().isEmpty()) {
            throw new RequestHashCalculatorException("Order must have at least one item");
        }

        for (var item : command.items()) {
            if (item.productId() == null || item.productId() <= 0) {
                throw new RequestHashCalculatorException("Product ID must be positive");
            }
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new RequestHashCalculatorException("Quantity must be positive");
            }
            if (item.unitPrice() == null || item.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new RequestHashCalculatorException("Unit price must be positive");
            }
        }

        BigDecimal totalAmount = command.items().stream()
                .map(item -> requireNormalizedAmount(item.unitPrice()).multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new RequestHash(sha256(serialize(command.customerId(), totalAmount, command.items())));
    }

    private static BigDecimal requireNormalizedAmount(BigDecimal amount) {
        if (amount == null) {
            throw new RequestHashCalculatorException("amount must not be null");
        }
        if (amount.signum() <= 0) {
            throw new RequestHashCalculatorException("amount must be positive");
        }

        var normalized = normalizeScale(amount);

        if (normalized.precision() > 12) {
            throw new RequestHashCalculatorException("amount exceeds NUMBER(12,2) precision");
        }
        return normalized;
    }

    private static BigDecimal normalizeScale(BigDecimal amount) {
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException _) {
            throw new RequestHashCalculatorException(
                    "amount must have at most two decimal places");
        }
    }

    private static byte[] serialize(Long customerId, BigDecimal totalAmount, List<CreateOrderCommand.OrderItemCommand> items) {
        // Calculate total size needed
        int itemsSize = items.stream()
                .mapToInt(item -> Long.BYTES + Integer.BYTES + Long.BYTES)
                .sum();
        int totalSize = Integer.BYTES + Long.BYTES + Long.BYTES + itemsSize;

        ByteBuffer buffer = ByteBuffer.allocate(totalSize);
        buffer.putInt(FORMAT_VERSION);
        buffer.putLong(customerId);
        buffer.putLong(requireNormalizedAmount(totalAmount).movePointRight(2).longValueExact());

        for (var item : items) {
            buffer.putLong(item.productId());
            buffer.putInt(item.quantity());
            buffer.putLong(requireNormalizedAmount(item.unitPrice()).movePointRight(2).longValueExact());
        }

        return buffer.array();
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }
}