package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;

public class PersistenceException extends RuntimeException {

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }

    public PersistenceException(String message) {
        super(message);
    }

    public String getCode() {
        return ExceptionCode.INTERNAL_ERROR;
    }
}