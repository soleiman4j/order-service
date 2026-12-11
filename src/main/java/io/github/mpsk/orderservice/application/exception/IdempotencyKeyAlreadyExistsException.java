package io.github.mpsk.orderservice.application.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;

public class IdempotencyKeyAlreadyExistsException
        extends AlreadyExistsException {

    public IdempotencyKeyAlreadyExistsException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public String getCode() {
        return ExceptionCode.IDEMPOTENCY_KEY_ALREADY_EXISTS;
    }

    @Override
    public String getDetail() {
        return "An idempotency key already exists for this customer.";
    }
}