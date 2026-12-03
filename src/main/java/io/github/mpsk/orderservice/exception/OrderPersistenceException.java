package io.github.mpsk.orderservice.exception;

public class OrderPersistenceException extends PersistenceException {

    public OrderPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}