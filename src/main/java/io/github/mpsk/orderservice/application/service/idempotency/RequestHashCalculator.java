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

@Component
public class RequestHashCalculator {

    private static final int FORMAT_VERSION = 1;

    public RequestHash calculate(CreateOrderCommand command) {
        switch (command) {
            case null ->
                    throw new RequestHashCalculatorException("CreateOrderCommand must not be null");
            case CreateOrderCommand(var customerId, var totalAmount, var _) -> {
                return new RequestHash(sha256(serialize(
                        requirePositiveCustomerId(customerId),
                        requireNormalizedAmount(totalAmount)
                )));
            }
        }
    }

    private static Long requirePositiveCustomerId(Long customerId) {
        return switch (customerId) {
            case null -> throw new RequestHashCalculatorException("customerId must not be null");
            case Long id when id > 0 -> id;
            default -> throw new RequestHashCalculatorException("customerId must be positive");
        };
    }

    private static BigDecimal requireNormalizedAmount(BigDecimal totalAmount) {
        if (totalAmount == null) {
            throw new RequestHashCalculatorException("totalAmount must not be null");
        }
        if (totalAmount.signum() <= 0) {
            throw new RequestHashCalculatorException("totalAmount must be positive");
        }

        var normalized = normalizeScale(totalAmount);

        if (normalized.precision() > 12) {
            throw new RequestHashCalculatorException("totalAmount exceeds NUMBER(12,2) precision");
        }
        return normalized;
    }

    private static BigDecimal normalizeScale(BigDecimal totalAmount) {
        try {
            return totalAmount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException _) {
            throw new RequestHashCalculatorException(
                    "totalAmount must have at most two decimal places");
        }
    }

    private static byte[] serialize(Long customerId, BigDecimal totalAmount) {
        return ByteBuffer.allocate(Integer.BYTES + Long.BYTES + Long.BYTES)
                .putInt(FORMAT_VERSION)
                .putLong(customerId)
                .putLong(totalAmount.movePointRight(2).longValueExact())
                .array();
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }
}