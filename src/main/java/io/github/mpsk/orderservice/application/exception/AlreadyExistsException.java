package io.github.mpsk.orderservice.application.exception;

public abstract class AlreadyExistsException extends RuntimeException {

    protected AlreadyExistsException(String message, Throwable cause) {
        super(message, cause);
    }

    public abstract String getCode();

    public abstract String getDetail();
}