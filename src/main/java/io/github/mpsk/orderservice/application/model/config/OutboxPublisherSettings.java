package io.github.mpsk.orderservice.application.model.config;

/**
 * Typed settings for the transactional outbox publisher.
 */
public record OutboxPublisherSettings(
        int batchSize,
        int leaseSeconds,
        int maxRetries,
        int baseBackoffSeconds,
        String ownerId
) {
    public OutboxPublisherSettings {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        if (leaseSeconds <= 0) {
            throw new IllegalArgumentException("leaseSeconds must be positive");
        }
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must not be negative");
        }
        if (baseBackoffSeconds <= 0) {
            throw new IllegalArgumentException("baseBackoffSeconds must be positive");
        }
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException("ownerId must not be blank");
        }
    }

    public java.time.Duration leaseDuration() {
        return java.time.Duration.ofSeconds(leaseSeconds);
    }

    /**
     * Exponential backoff with a cap at 300 seconds.
     */
    public long backoffSeconds(int retryNumber) {
        int exponent = Math.max(0, retryNumber - 1);
        long delay = (long) baseBackoffSeconds * (1L << Math.min(exponent, 10));
        return Math.min(delay, 300L);
    }
}
