package io.github.mpsk.orderservice.application.exception;

public abstract class NotFoundException extends RuntimeException {

    protected NotFoundException(String message) {
        super(message);
    }

    public abstract String getCode();

    public abstract String getDetail();
}
