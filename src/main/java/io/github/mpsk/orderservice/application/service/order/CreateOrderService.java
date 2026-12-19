package io.github.mpsk.orderservice.application.service.order;

import io.github.mpsk.orderservice.application.exception.IdempotencyConflictException;
import io.github.mpsk.orderservice.application.exception.IdempotencyKeyAlreadyExistsException;
import io.github.mpsk.orderservice.application.exception.IdempotencyPersistenceException;
import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.application.model.event.OrderCreatedEvent;
import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.application.port.in.CreateOrderUseCase;
import io.github.mpsk.orderservice.application.port.out.IdempotencyRepository;
import io.github.mpsk.orderservice.application.port.out.JsonSerializer;
import io.github.mpsk.orderservice.application.port.out.OrderRepository;
import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.application.service.idempotency.RequestHashCalculator;
import io.github.mpsk.orderservice.domain.idempotency.exception.IdempotencyDomainException;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import io.github.mpsk.orderservice.domain.model.Order;
import io.github.mpsk.orderservice.domain.model.OrderItem;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CreateOrderService implements CreateOrderUseCase {

    private static final String ORDER_CREATED_MESSAGE_TYPE = "OrderCreated";
    private static final String ORDER_EVENTS_TOPIC = "order.events.v1";

    private final OrderRepository orderRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final OutboxRepository outboxRepository;
    private final RequestHashCalculator requestHashCalculator;
    private final JsonSerializer jsonSerializer;
    private final Clock clock;

    @Transactional
    @Override
    @Deprecated
    public Order create(Long customerId, BigDecimal totalAmount) {
        // This deprecated method is kept for backward compatibility but creates an order with a dummy item
        // In practice, this should not be used - orders must have items
        var dummyItem = new OrderItem(1L, 1, BigDecimal.ONE, clock);
        return orderRepository.saveOrder(new Order(customerId, List.of(dummyItem), clock));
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

        List<OrderItem> items = command.items().stream()
                .map(i -> new OrderItem(i.productId(), i.quantity(), i.unitPrice(), clock))
                .toList();

        var savedOrder = orderRepository.saveOrder(
                new Order(command.customerId(), items, clock)
        );

        // Record the outbox event in the same local transaction as the order
        // write so rollback never leaves a publishable message behind (REL-01).
        outboxRepository.save(OutboxMessage.createPending(
                ORDER_CREATED_MESSAGE_TYPE,
                ORDER_EVENTS_TOPIC,
                jsonSerializer.serialize(toEvent(savedOrder)),
                ZonedDateTime.now(clock)
        ));

        var result = toResult(savedOrder);

        idempotencyRepository.complete(
                command.customerId(),
                command.idempotencyKey(),
                savedOrder.id(),
                jsonSerializer.serialize(result)
        );

        return result;
    }

    private static void validate(CreateOrderCommand command) {
        if (command == null) {
            throw new IdempotencyDomainException("Command must not be null");
        }
        if (command.idempotencyKey() == null) {
            throw new IdempotencyDomainException("Idempotency key must not be null");
        }
        if (command.items() == null || command.items().isEmpty()) {
            throw new IdempotencyDomainException("Order must have at least one item");
        }
        for (var item : command.items()) {
            if (item.productId() == null || item.productId() <= 0) {
                throw new IdempotencyDomainException("Product ID must be positive");
            }
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new IdempotencyDomainException("Quantity must be positive");
            }
            if (item.unitPrice() == null || item.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IdempotencyDomainException("Unit price must be positive");
            }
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

    private static OrderCreatedEvent toEvent(Order o) {
        List<OrderCreatedEvent.OrderItem> itemEvents = o.items().stream()
                .map(item -> new OrderCreatedEvent.OrderItem(
                        item.productId(),
                        item.quantity(),
                        item.unitPrice(),
                        item.lineTotal()
                ))
                .toList();
        return new OrderCreatedEvent(
                o.id(),
                o.customerId(),
                o.totalAmount(),
                o.createdAt(),
                itemEvents
        );
    }

    private static CreateOrderResult toResult(Order o) {
        List<CreateOrderResult.OrderItemResult> itemResults = o.items().stream()
                .map(item -> new CreateOrderResult.OrderItemResult(
                        item.productId(),
                        item.quantity(),
                        item.unitPrice(),
                        item.lineTotal()
                ))
                .toList();
        return new CreateOrderResult(
                o.id(),
                o.customerId(),
                o.status(),
                o.totalAmount(),
                o.createdAt(),
                o.lastModifiedAt(),
                itemResults
        );
    }
}