package io.github.mpsk.orderservice.application.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;

public class AlreadyExistsException extends ApplicationException {
    public AlreadyExistsException(String message, Throwable cause) {
        super(message, cause, ExceptionCode.INVALID_REQUEST);
    }

    public AlreadyExistsException(String message) {
        this(message, null);
    }
}