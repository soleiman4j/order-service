package io.github.mpsk.orderservice.exception;

public class DomainException extends RuntimeException {
    public DomainException(String message) {
        super(message);
    }

    public String getCode() {
        return ExceptionCode.INVALID_REQUEST;
    }
}