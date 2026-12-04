package io.github.mpsk.orderservice.application.idempotency;

import io.github.mpsk.orderservice.application.dto.CreateOrderCommand;
import io.github.mpsk.orderservice.domain.idempotency.RequestHash;
import io.github.mpsk.orderservice.exception.RequestHashCalculatorException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class RequestHashCalculator {
    private static final int FORMAT_VERSION = 1;

    public RequestHash calculate(CreateOrderCommand command) {
        if (command == null) {
            throw new RequestHashCalculatorException("CreateOrderCommand must not be null");
        }
        return new RequestHash(
                sha256(
                        serialize(
                                validateAndGetCustomerId(command),
                                validateAndNormalizeTotalAmount(command)
                        )
                )
        );
    }

    private BigDecimal validateAndNormalizeTotalAmount(CreateOrderCommand command) {
        BigDecimal totalAmount = command.totalAmount();
        if (totalAmount == null) {
            throw new RequestHashCalculatorException("totalAmount must not be null");
        }

        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RequestHashCalculatorException("totalAmount must be positive");
        }
        BigDecimal normalizedTotalAmount;

        try {
            normalizedTotalAmount = totalAmount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new RequestHashCalculatorException("totalAmount must have at most two decimal places");
        }

        if (normalizedTotalAmount.precision() > 12) {
            throw new RequestHashCalculatorException("totalAmount exceeds NUMBER(12,2) precision");
        }
        return normalizedTotalAmount;
    }

    private Long validateAndGetCustomerId(CreateOrderCommand command) {
        Long customerId = command.customerId();
        if (customerId == null) {
            throw new RequestHashCalculatorException("customerId must not be null");
        }
        if (customerId <= 0) {
            throw new RequestHashCalculatorException("customerId must be positive");
        }
        return customerId;
    }

    private byte[] serialize(Long customerId, BigDecimal totalAmount) {
        long amountInMinorUnits = totalAmount
                .movePointRight(2)
                .longValueExact();

        return ByteBuffer.allocate(Integer.BYTES + Long.BYTES + Long.BYTES)
                .putInt(FORMAT_VERSION)
                .putLong(customerId)
                .putLong(amountInMinorUnits)
                .array();
    }

    private byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", exception);
        }
    }
}
