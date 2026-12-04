package io.github.mpsk.orderservice.application.service;

import io.github.mpsk.orderservice.application.dto.CreateOrderCommand;
import io.github.mpsk.orderservice.application.dto.CreateOrderResult;
import io.github.mpsk.orderservice.application.port.input.CreateOrderUseCase;
import io.github.mpsk.orderservice.application.port.output.OrderRepository;
import io.github.mpsk.orderservice.domain.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;

@Service
public class CreateOrderService implements CreateOrderUseCase {

    private final OrderRepository orderRepository;
    private final Clock clock;

    public CreateOrderService(OrderRepository orderRepository, Clock clock) {
        this.orderRepository = orderRepository;
        this.clock = clock;
    }

    @Transactional
    @Override
    public Order create(Long customerId, BigDecimal totalAmount) {
        Order order = new Order(customerId, totalAmount, clock);
        return orderRepository.saveOrder(order);
    }

    @Transactional
    @Override
    public CreateOrderResult create(CreateOrderCommand command) {
        Order order = new Order(command.customerId(), command.totalAmount(), clock);
        Order savedOrder = orderRepository.saveOrder(order);
        return new CreateOrderResult(
                savedOrder.getId(),
                savedOrder.getCustomerId(),
                savedOrder.getStatus(),
                savedOrder.getTotalAmount(),
                savedOrder.getCreatedAt(),
                savedOrder.getLastModifiedAt()
        );
    }
}
