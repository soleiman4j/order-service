package io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.converter;

import java.nio.ByteBuffer;
import java.util.UUID;

public final class UuidConverter {

    private UuidConverter() {
        throw new AssertionError("UuidConverter class must not be instantiated");
    }

    public static byte[] toBytes(UUID uuid) {
        ByteBuffer buffer = ByteBuffer.allocate(16);

        buffer.putLong(uuid.getMostSignificantBits());
        buffer.putLong(uuid.getLeastSignificantBits());

        return buffer.array();
    }

    public static UUID fromBytes(byte[] bytes) {
        if (bytes == null || bytes.length != 16) {
            throw new IllegalArgumentException(
                    "UUID must contain exactly 16 bytes"
            );
        }

        ByteBuffer buffer = ByteBuffer.wrap(bytes);

        return new UUID(
                buffer.getLong(),
                buffer.getLong()
        );
    }
}