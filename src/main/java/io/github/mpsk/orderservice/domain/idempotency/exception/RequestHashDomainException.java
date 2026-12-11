package io.github.mpsk.orderservice.domain.idempotency.exception;

import io.github.mpsk.orderservice.domain.exception.DomainException;

public class RequestHashDomainException extends DomainException {
    public RequestHashDomainException(String message) {
        super(message);
    }
}