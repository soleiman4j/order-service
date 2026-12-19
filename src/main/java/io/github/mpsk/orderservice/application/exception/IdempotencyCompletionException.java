package io.github.mpsk.orderservice.application.exception;

public class IdempotencyCompletionException extends RuntimeException {

    public IdempotencyCompletionException(String message) {
        super(message);
    }
}