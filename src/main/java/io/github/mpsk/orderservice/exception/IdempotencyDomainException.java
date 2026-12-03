package io.github.mpsk.orderservice.exception;

public class IdempotencyDomainException extends DomainException {
    public IdempotencyDomainException(String message) {
        super(message);
    }
}