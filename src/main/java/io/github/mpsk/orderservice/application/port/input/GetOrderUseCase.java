package io.github.mpsk.orderservice.application.port.input;

import io.github.mpsk.orderservice.domain.Order;

public interface GetOrderUseCase {
    Order get(Long id);
}
