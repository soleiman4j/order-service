package io.github.mpsk.orderservice.application.exception;

public class IdempotencyPersistenceException extends RuntimeException {
    public IdempotencyPersistenceException(String message) {
        super(message);
    }

    public IdempotencyPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}