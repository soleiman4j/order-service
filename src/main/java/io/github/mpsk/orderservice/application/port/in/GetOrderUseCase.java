package io.github.mpsk.orderservice.application.port.in;

import io.github.mpsk.orderservice.domain.model.Order;

public interface GetOrderUseCase {
    Order get(Long id);
}
