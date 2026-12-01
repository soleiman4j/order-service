package io.github.mpsk.orderservice.exception;

public class OrderPersistenceException extends RuntimeException {

    public OrderPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}