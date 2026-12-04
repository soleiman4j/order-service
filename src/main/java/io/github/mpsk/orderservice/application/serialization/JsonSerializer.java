package io.github.mpsk.orderservice.application.serialization;

public interface JsonSerializer {
    String serialize(Object object);

    <T> T deserialize(String json, Class<T> type);
}
