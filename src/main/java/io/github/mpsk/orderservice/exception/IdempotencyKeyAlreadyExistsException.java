package io.github.mpsk.orderservice.exception;

public class IdempotencyKeyAlreadyExistsException
        extends AlreadyExistsException {

    public IdempotencyKeyAlreadyExistsException(String message, Throwable cause) {
        super(message, cause);
    }

    @Override
    public String getCode() {
        return ExceptionCode.IDEMPOTENCY_KEY_ALREADY_EXISTS;
    }

    @Override
    public String getDetail() {
        return "An idempotency key already exists for this customer.";
    }
}