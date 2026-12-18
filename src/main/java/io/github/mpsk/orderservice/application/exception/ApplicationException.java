package io.github.mpsk.orderservice.application.exception;

public class ApplicationException extends RuntimeException {
    private final String code;

    public ApplicationException(String message, String code) {
        super(message);
        this.code = code;
    }

    public ApplicationException(String message, Throwable cause, String code) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public String getDetail() {
        return getMessage();
    }
}