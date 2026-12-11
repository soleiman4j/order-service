package io.github.mpsk.orderservice.infrastructure.adapter.in.web.exception;

public final class ExceptionCode {
    private ExceptionCode() {
        throw new AssertionError("ExceptionCode class must not be instantiated");
    }

    public static final String INVALID_REQUEST = "INVALID_REQUEST";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    public static final String ORDER_NOT_FOUND = "ORDER_NOT_FOUND";
    public static final String IDEMPOTENCY_KEY_ALREADY_EXISTS = "IDEMPOTENCY_KEY_ALREADY_EXISTS";
    public static final String IDEMPOTENCY_PAYLOAD_MISMATCH = "IDEMPOTENCY_PAYLOAD_MISMATCH";
}
