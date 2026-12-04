package io.github.mpsk.orderservice.exception;

public class RequestHashCalculatorException extends RuntimeException {
    public RequestHashCalculatorException(String message) {
        super(message);
    }

    public RequestHashCalculatorException(String message, Throwable cause) {
        super(message, cause);
    }
}