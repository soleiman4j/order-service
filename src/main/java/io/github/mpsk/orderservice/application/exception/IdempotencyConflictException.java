package io.github.mpsk.orderservice.application.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;

public class IdempotencyConflictException extends RuntimeException {
    private final String detail;

    public IdempotencyConflictException(String message) {
        super(message);
        this.detail = message;
    }

    public String getDetail() {
        return detail;
    }

    public String getCode() {
        return ExceptionCode.IDEMPOTENCY_PAYLOAD_MISMATCH;
    }
}
