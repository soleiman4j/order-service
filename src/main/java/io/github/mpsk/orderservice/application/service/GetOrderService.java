package io.github.mpsk.orderservice.application.service;

import io.github.mpsk.orderservice.application.port.input.GetOrderUseCase;
import io.github.mpsk.orderservice.application.port.output.OrderRepository;
import io.github.mpsk.orderservice.domain.Order;
import io.github.mpsk.orderservice.exception.OrderDomainException;
import io.github.mpsk.orderservice.exception.OrderNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetOrderService implements GetOrderUseCase {

    private final OrderRepository orderRepository;

    @Override
    public Order get(Long id) {
        return orderRepository.findById(validateId(id))
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found with id: " + id
                ));
    }

    private static Long validateId(Long id) {
        return switch (id) {
            case null -> throw new OrderDomainException("Order id must not be null");
            case Long validId when validId > 0L -> validId;
            default -> throw new OrderDomainException("Order id must be positive");
        };
    }
}
