package io.github.mpsk.orderservice.exception;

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
