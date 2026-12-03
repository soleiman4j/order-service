package io.github.mpsk.orderservice.application.port.output;

import io.github.mpsk.orderservice.domain.idempotency.IdempotencyRecord;
import io.github.mpsk.orderservice.domain.idempotency.RequestHash;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyRepository {
    void reserve(Long customerId, UUID idempotencyKey, RequestHash requestHash);

    Optional<IdempotencyRecord> find(Long customerId, UUID idempotencyKey);

    void complete(Long customerId, UUID idempotencyKey, Long orderId, String responseSnapshot);
}