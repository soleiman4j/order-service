package io.github.mpsk.orderservice.domain.idempotency.model;

import io.github.mpsk.orderservice.domain.idempotency.exception.RequestHashDomainException;

import java.util.Arrays;

public record RequestHash(byte[] value) {
    public static final int LENGTH = 32;

    public RequestHash(byte[] value) {
        if (value == null) {
            throw new RequestHashDomainException("requestHash must not be null");
        }
        if (value.length != LENGTH) {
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

    @Override
    public String toString() {
        return "RequestHash[" + Arrays.toString(value) + "]";
    }
}