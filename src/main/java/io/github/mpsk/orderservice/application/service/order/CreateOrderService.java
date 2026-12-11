package io.github.mpsk.orderservice.application.service.order;

import io.github.mpsk.orderservice.application.exception.IdempotencyConflictException;
import io.github.mpsk.orderservice.application.exception.IdempotencyKeyAlreadyExistsException;
import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.application.port.in.CreateOrderUseCase;
import io.github.mpsk.orderservice.application.port.out.IdempotencyRepository;
import io.github.mpsk.orderservice.application.port.out.JsonSerializer;
import io.github.mpsk.orderservice.application.port.out.OrderRepository;
import io.github.mpsk.orderservice.application.service.idempotency.RequestHashCalculator;
import io.github.mpsk.orderservice.domain.idempotency.exception.IdempotencyDomainException;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import io.github.mpsk.orderservice.domain.model.Order;
import io.github.mpsk.orderservice.infrastructure.adapter.out.persistence.exception.IdempotencyPersistenceException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;

@Service
@RequiredArgsConstructor
public class CreateOrderService implements CreateOrderUseCase {

    private final OrderRepository orderRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final RequestHashCalculator requestHashCalculator;
    private final JsonSerializer jsonSerializer;
    private final Clock clock;

    @Transactional
    @Override
    public Order create(Long customerId, BigDecimal totalAmount) {
        return orderRepository.saveOrder(new Order(customerId, totalAmount, clock));
    }

    @Transactional
    @Override
    public CreateOrderResult create(CreateOrderCommand command) {
        validate(command);
        var requestHash = requestHashCalculator.calculate(command);

        try {
            idempotencyRepository.reserve(command.customerId(), command.idempotencyKey(), requestHash);
        } catch (IdempotencyKeyAlreadyExistsException ex) {
            return replay(command, requestHash, ex);
        }

        var savedOrder = orderRepository.saveOrder(
                new Order(
                        command.customerId(), command.totalAmount(), clock
                )
        );

        var result = toResult(savedOrder);

        idempotencyRepository.complete(
                command.customerId(),
                command.idempotencyKey(),
                savedOrder.getId(),
                jsonSerializer.serialize(result)
        );

        return result;
    }

    private static void validate(CreateOrderCommand command) {
        switch (command) {
            case null -> throw new IdempotencyDomainException("Command must not be null");
            case CreateOrderCommand(var _, var _, var key) when key == null ->
                    throw new IdempotencyDomainException("Idempotency key must not be null");
            default -> {}
        }
    }

    private CreateOrderResult replay(
            CreateOrderCommand command,
            RequestHash requestHash,
            IdempotencyKeyAlreadyExistsException cause) {

        var existing = idempotencyRepository
                .find(command.customerId(), command.idempotencyKey())
                .orElseThrow(() -> new IdempotencyPersistenceException(
                        "Idempotency record not found after duplicate key detection", cause));

        if (!existing.requestHash().equals(requestHash)) {
            throw new IdempotencyConflictException(
                    "Idempotency key payload mismatch for key: " + command.idempotencyKey());
        }
        if (!existing.isCompleted()) {
            throw new IdempotencyPersistenceException(
                    "Idempotency record exists but is incomplete for key: " + command.idempotencyKey());
        }
        return jsonSerializer.deserialize(existing.responseSnapshot(), CreateOrderResult.class);
    }

    private static CreateOrderResult toResult(Order o) {
        return new CreateOrderResult(
                o.getId(),
                o.getCustomerId(),
                o.getStatus(),
                o.getTotalAmount(),
                o.getCreatedAt(),
                o.getLastModifiedAt()
        );
    }
}