package io.github.mpsk.orderservice.application.port.input;

import io.github.mpsk.orderservice.domain.Order;

import java.math.BigDecimal;

public interface CreateOrderUseCase {
    Order create(Long customerId, BigDecimal totalAmount);
}
