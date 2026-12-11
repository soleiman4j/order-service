package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception;

public class OrderPersistenceException extends PersistenceException {

    public OrderPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}