package io.github.mpsk.orderservice.exception;

public class IdempotencyCompletionException extends RuntimeException {

    public IdempotencyCompletionException(String message) {
        super(message);
    }
}