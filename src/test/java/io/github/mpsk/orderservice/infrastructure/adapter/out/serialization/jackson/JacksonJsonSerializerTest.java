package io.github.mpsk.orderservice.infrastructure.adapter.out.serialization.jackson;

import io.github.mpsk.orderservice.application.exception.JsonSerializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class JacksonJsonSerializerTest {

    private JacksonJsonSerializer serializer;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        serializer = new JacksonJsonSerializer(jsonMapper);
    }

    @Test
    void serialize_shouldThrowExceptionForCircularReference() {
        CyclicDto dto = new CyclicDto();
        dto.self = dto;

        JsonSerializationException exception = assertThrows(
                JsonSerializationException.class,
                () -> serializer.serialize(dto)
        );

        assertNotNull(exception.getCause());
    }

    private static class CyclicDto {
        public CyclicDto self;
    }

    @Test
    void serialize_shouldReturnJsonForValidObject() {
        TestDto dto = new TestDto(10L, "test");

        String json = serializer.serialize(dto);

        assertTrue(json.contains("\"id\":10"));
        assertTrue(json.contains("\"name\":\"test\""));
    }

    @Test
    void serialize_shouldRejectNullObject() {
        assertThrows(
                IllegalArgumentException.class,
                () -> serializer.serialize(null)
        );
    }

    @Test
    void deserialize_shouldReturnObjectForValidJson() {
        String json = """
                {
                    "id": 10,
                    "name": "test"
                }
                """;

        TestDto result = serializer.deserialize(json, TestDto.class);

        assertEquals(10L, result.id());
        assertEquals("test", result.name());
    }

    @Test
    void deserialize_shouldRejectNullJson() {
        assertThrows(
                IllegalArgumentException.class,
                () -> serializer.deserialize(null, TestDto.class)
        );
    }

    @Test
    void deserialize_shouldRejectBlankJson() {
        assertThrows(
                IllegalArgumentException.class,
                () -> serializer.deserialize("   ", TestDto.class)
        );
    }

    @Test
    void deserialize_shouldRejectNullTargetType() {
        assertThrows(
                IllegalArgumentException.class,
                () -> serializer.deserialize("{}", null)
        );
    }

    @Test
    void deserialize_shouldThrowExceptionForMalformedJson() {
        String json = """
                {
                    "id":
                """;

        JsonSerializationException exception = assertThrows(
                JsonSerializationException.class,
                () -> serializer.deserialize(json, TestDto.class)
        );

        assertNotNull(exception.getCause());
        assertTrue(exception.getMessage().contains(TestDto.class.getName()));
    }

    @Test
    void deserialize_shouldRejectJsonNull() {
        JsonSerializationException exception = assertThrows(
                JsonSerializationException.class,
                () -> serializer.deserialize("null", TestDto.class)
        );

        assertTrue(exception.getMessage().contains("null"));
    }

    @Test
    void deserialize_shouldIncludeMappingPathWhenFieldIsInvalid() {
        String json = """
                {
                    "id": "not-a-number",
                    "name": "test"
                }
                """;

        JsonSerializationException exception = assertThrows(
                JsonSerializationException.class,
                () -> serializer.deserialize(json, TestDto.class)
        );

        assertNotNull(exception.getCause());
        assertTrue(exception.getMessage().contains("id"));
    }

    private record TestDto(Long id, String name) {
    }
}
