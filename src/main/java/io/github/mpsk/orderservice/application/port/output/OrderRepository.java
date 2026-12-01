package io.github.mpsk.orderservice.application.port.output;

import io.github.mpsk.orderservice.domain.Order;

import java.util.Optional;

public interface OrderRepository {
    Optional<Order> findById(Long id);
    Order saveOrder(Order order);
}
