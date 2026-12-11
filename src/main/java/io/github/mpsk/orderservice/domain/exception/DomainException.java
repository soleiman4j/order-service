package io.github.mpsk.orderservice.domain.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;

public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }

    public String getCode() {
        return ExceptionCode.INVALID_REQUEST;
    }
}