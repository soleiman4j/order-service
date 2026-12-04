package io.github.mpsk.orderservice.domain.idempotency;

import io.github.mpsk.orderservice.exception.RequestHashDomainException;

import java.util.Arrays;

public record RequestHash(byte[] value) {
        private static final int HASH_LENGTH = 32;

    public RequestHash(byte[] value) {
        if (value == null) {
            throw new RequestHashDomainException("requestHash must not be null");
        }
        if (value.length != HASH_LENGTH) {
            throw new RequestHashDomainException(
                    "Request hash must contain exactly 32 bytes"
            );
        }
        this.value = value.clone();
    }

    @Override
    public byte[] value() {
        return value.clone();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RequestHash that)) return false;
        return Arrays.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(value);
    }
}
