package io.github.mpsk.orderservice.application.service;

import io.github.mpsk.orderservice.application.port.input.GetOrderUseCase;
import io.github.mpsk.orderservice.application.port.output.OrderRepository;
import io.github.mpsk.orderservice.domain.Order;
import io.github.mpsk.orderservice.exception.OrderDomainException;
import io.github.mpsk.orderservice.exception.OrderNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class GetOrderService implements GetOrderUseCase {

    private final OrderRepository orderRepository;

    public GetOrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public Order get(Long id) {
        if (id == null) {
            throw new OrderDomainException("Order id must not be null");
        }
        if (id <= 0L) {
            throw new OrderDomainException("Order id must be positive");
        }

        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found with id: " + id
                ));
    }
}
