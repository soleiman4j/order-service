package io.github.mpsk.orderservice.application.port.input;

import io.github.mpsk.orderservice.application.dto.CreateOrderCommand;
import io.github.mpsk.orderservice.application.dto.CreateOrderResult;
import io.github.mpsk.orderservice.domain.Order;

import java.math.BigDecimal;

public interface CreateOrderUseCase {
    @Deprecated
    Order create(Long customerId, BigDecimal totalAmount);
    CreateOrderResult create(CreateOrderCommand command);
}
