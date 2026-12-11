package io.github.mpsk.orderservice.application.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;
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
