package io.github.mpsk.orderservice.exception;

import lombok.Getter;

@Getter
public class IdempotencyConflictException extends RuntimeException {
    private final String detail;

    public IdempotencyConflictException(String message) {
        super(message);
        this.detail = message;
    }

    public String getCode() {
        return ExceptionCode.IDEMPOTENCY_PAYLOAD_MISMATCH;
    }
}
