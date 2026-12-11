package io.github.mpsk.orderservice.infrastructure.adapter.out.serialization.jackson;

import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.domain.model.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateOrderResultSerializationTest {

    private JacksonJsonSerializer serializer;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        serializer = new JacksonJsonSerializer(jsonMapper);
    }

    @Test
    void serializeAndDeserialize_shouldPreserveCreateOrderResult() {
        CreateOrderResult original = new CreateOrderResult(
                125L,
                42L,
                OrderStatus.PENDING,
                new BigDecimal("1250.50"),
                Instant.parse("2026-12-04T06:30:15.123456Z"),
                Instant.parse("2026-12-04T06:30:15.123456Z")
        );

        String snapshot = serializer.serialize(original);

        CreateOrderResult restored = serializer.deserialize(
                snapshot,
                CreateOrderResult.class
        );

        assertEquals(original, restored);
    }

    @Test
    void serialize_shouldPreserveExpectedJsonRepresentations() {
        CreateOrderResult result = new CreateOrderResult(
                125L,
                42L,
                OrderStatus.PENDING,
                new BigDecimal("1250.50"),
                Instant.parse("2026-12-04T06:30:15.123456Z"),
                Instant.parse("2026-12-04T06:30:15.123456Z")
        );

        String snapshot = serializer.serialize(result);

        assertTrue(snapshot.contains("\"status\":\"PENDING\""));
        assertTrue(snapshot.contains("\"totalAmount\":1250.50"));
        assertTrue(snapshot.contains("\"createdAt\":\"2026-12-04T06:30:15.123456Z\""));
    }
}
