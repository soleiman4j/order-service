package io.github.mpsk.orderservice.domain.idempotency.model;


import io.github.mpsk.orderservice.domain.idempotency.exception.IdempotencyDomainException;
import io.github.mpsk.orderservice.domain.idempotency.exception.RequestHashDomainException;

import java.time.Instant;
import java.util.UUID;

public record IdempotencyRecord(
        Long customerId,
        UUID idempotencyKey,
        RequestHash requestHash,
        Long orderId,
        String responseSnapshot,
        Instant createdAt
) {
    public IdempotencyRecord {
        if (customerId == null) {
            throw new IdempotencyDomainException("customerId must not be null");
        }
        if (customerId <= 0) {
            throw new IdempotencyDomainException("customerId must be positive");
        }

        if (idempotencyKey == null) {
            throw new IdempotencyDomainException("idempotencyKey must not be null");
        }

        if (requestHash == null) {
            throw new RequestHashDomainException("requestHash must not be null");
        }
        if (createdAt == null) {
            throw new IdempotencyDomainException("createdAt must not be null");
        }

        if ((orderId == null) != (responseSnapshot == null)) {
            throw new IdempotencyDomainException(
                    "orderId and responseSnapshot must both be null or non-null"
            );
        }

        if (orderId != null && orderId <= 0) {
            throw new IdempotencyDomainException(
                    "orderId must be positive"
            );
        }

        if (responseSnapshot != null && responseSnapshot.isBlank()) {
            throw new IdempotencyDomainException(
                    "responseSnapshot must not be blank"
            );
        }
    }

    public static IdempotencyRecord reserve(
            Long customerId,
            UUID idempotencyKey,
            RequestHash requestHash,
            Instant createdAt
    ) {
        return new IdempotencyRecord(
                customerId,
                idempotencyKey,
                requestHash,
                null,
                null,
                createdAt
        );
    }

    public static IdempotencyRecord reconstitute(
            Long customerId,
            UUID idempotencyKey,
            RequestHash requestHash,
            Long orderId,
            String responseSnapshot,
            Instant createdAt
    ) {
        return new IdempotencyRecord(
                customerId,
                idempotencyKey,
                requestHash,
                orderId,
                responseSnapshot,
                createdAt
        );
    }

    public boolean isCompleted() {
        return orderId != null;
    }

    public IdempotencyRecord complete(
            Long orderId,
            String responseSnapshot
    ) {
        if (isCompleted()) {
            throw new IdempotencyDomainException(
                    "Idempotency record is already completed"
            );
        }

        return new IdempotencyRecord(
                customerId,
                idempotencyKey,
                requestHash,
                orderId,
                responseSnapshot,
                createdAt
        );
    }
}
