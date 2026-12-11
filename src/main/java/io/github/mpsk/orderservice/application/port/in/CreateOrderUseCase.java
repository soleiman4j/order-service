package io.github.mpsk.orderservice.application.port.in;

import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.domain.model.Order;

import java.math.BigDecimal;

public interface CreateOrderUseCase {
    @Deprecated
    Order create(Long customerId, BigDecimal totalAmount);
    CreateOrderResult create(CreateOrderCommand command);
}
