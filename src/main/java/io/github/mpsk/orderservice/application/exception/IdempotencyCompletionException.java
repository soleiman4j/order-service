package io.github.mpsk.orderservice.application.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.PersistenceException;

public class IdempotencyCompletionException extends PersistenceException {

    public IdempotencyCompletionException(String message) {
        super(message);
    }
}