package io.github.mpsk.orderservice.application.exception;

import io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception.ExceptionCode;

public class OrderNotFoundException extends NotFoundException {
    public OrderNotFoundException(String message) {
        super(message);
    }

    @Override
    public String getCode() {
        return ExceptionCode.ORDER_NOT_FOUND;
    }

    @Override
    public String getDetail() {
        return "The requested order was not found.";
    }
}
