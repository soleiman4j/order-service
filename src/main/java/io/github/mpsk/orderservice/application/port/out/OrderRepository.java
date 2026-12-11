package io.github.mpsk.orderservice.application.port.out;

import io.github.mpsk.orderservice.domain.model.Order;

import java.util.Optional;

public interface OrderRepository {
    Optional<Order> findById(Long id);
    Order saveOrder(Order order);
}
