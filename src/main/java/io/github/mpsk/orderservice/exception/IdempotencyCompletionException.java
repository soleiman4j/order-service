package io.github.mpsk.orderservice.exception;

public class IdempotencyCompletionException extends PersistenceException {

    public IdempotencyCompletionException(String message) {
        super(message);
    }
}