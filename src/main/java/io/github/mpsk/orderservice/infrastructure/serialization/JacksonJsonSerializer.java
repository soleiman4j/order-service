package io.github.mpsk.orderservice.infrastructure.serialization;

import io.github.mpsk.orderservice.application.serialization.JsonSerializer;
import io.github.mpsk.orderservice.exception.JsonSerializationException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class JacksonJsonSerializer implements JsonSerializer {

    private final JsonMapper jsonMapper;

    public JacksonJsonSerializer(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public String serialize(Object object) {
        if (object == null) {
            throw new IllegalArgumentException("Object must not be null");
        }

        try {
            return jsonMapper.writeValueAsString(object);
        } catch (JacksonException exception) {
            throw new JsonSerializationException(
                    "Failed to serialize object of type: "
                            + object.getClass().getName(),
                    exception
            );
        }
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException(
                    "JSON must not be null or blank"
            );
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Target type must not be null"
            );
        }

        try {
            T result = jsonMapper.readValue(json, type);

            if (result == null) {
                throw new JsonSerializationException(
                        "Deserialization produced null for type: "
                                + type.getName(),
                        null
                );
            }

            return result;

        } catch (JacksonException exception) {
            throw new JsonSerializationException(
                    buildDeserializationErrorMessage(type, exception),
                    exception
            );
        }
    }

    private String buildDeserializationErrorMessage(
            Class<?> type,
            JacksonException exception
    ) {
        String message = "Failed to deserialize JSON into type: "
                + type.getName();

        if (exception instanceof DatabindException databindException) {
            String path = databindException.getPathReference();

            if (path != null && !path.isBlank()) {
                message += ". Mapping path: " + path;
            }
        }

        return message;
    }
}