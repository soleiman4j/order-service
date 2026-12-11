package io.github.mpsk.orderservice.domain.idempotency.exception;

import io.github.mpsk.orderservice.domain.exception.DomainException;

public class IdempotencyDomainException extends DomainException {
    public IdempotencyDomainException(String message) {
        super(message);
    }
}