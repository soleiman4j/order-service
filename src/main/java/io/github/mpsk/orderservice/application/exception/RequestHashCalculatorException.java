package io.github.mpsk.orderservice.application.exception;

public class RequestHashCalculatorException extends RuntimeException {
    public RequestHashCalculatorException(String message) {
        super(message);
    }
}