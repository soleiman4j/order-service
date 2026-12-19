package io.github.mpsk.orderservice.application.exception;

/**
 * Raised when an inbox message record exists but has not been marked processed
 * yet, which means another consumer is currently handling it.
 */
public class InboxMessageInProgressException extends ApplicationException {

    public InboxMessageInProgressException(String message) {
        super(message, "INBOX_MESSAGE_IN_PROGRESS");
    }
}
