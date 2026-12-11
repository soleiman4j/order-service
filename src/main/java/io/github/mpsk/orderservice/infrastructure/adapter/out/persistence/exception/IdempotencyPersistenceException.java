package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception;

public class IdempotencyPersistenceException extends PersistenceException {

    public IdempotencyPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }

    public IdempotencyPersistenceException(String message) {
        super(message);
    }
}