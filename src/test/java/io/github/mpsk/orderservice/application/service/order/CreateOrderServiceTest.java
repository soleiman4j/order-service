package io.github.mpsk.orderservice.application.service.order;

import io.github.mpsk.orderservice.application.exception.IdempotencyConflictException;
import io.github.mpsk.orderservice.application.exception.IdempotencyKeyAlreadyExistsException;
import io.github.mpsk.orderservice.application.model.command.CreateOrderCommand;
import io.github.mpsk.orderservice.application.model.result.CreateOrderResult;
import io.github.mpsk.orderservice.application.port.out.IdempotencyRepository;
import io.github.mpsk.orderservice.application.port.out.JsonSerializer;
import io.github.mpsk.orderservice.application.port.out.OrderRepository;
import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.application.service.idempotency.RequestHashCalculator;
import io.github.mpsk.orderservice.domain.idempotency.exception.IdempotencyDomainException;
import io.github.mpsk.orderservice.domain.idempotency.model.IdempotencyRecord;
import io.github.mpsk.orderservice.domain.idempotency.model.RequestHash;
import io.github.mpsk.orderservice.domain.model.Order;
import io.github.mpsk.orderservice.domain.model.OrderStatus;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreateOrderServiceTest {

    private static final Long CUSTOMER_ID = 1L;
    private static final Long ORDER_ID = 42L;
    private static final BigDecimal UNIT_PRICE = new BigDecimal("100.00");
    private static final int QUANTITY = 1;
    private static final BigDecimal AMOUNT = UNIT_PRICE.multiply(BigDecimal.valueOf(QUANTITY));
    private static final String SNAPSHOT = "{\"id\":42}";
    private static final Instant FIXED_TIME = Instant.parse("2026-01-01T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(FIXED_TIME, ZoneId.of("UTC"));

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private IdempotencyRepository idempotencyRepository;

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private JsonSerializer jsonSerializer;

    private RequestHashCalculator requestHashCalculator;
    private CreateOrderService createOrderService;

    @BeforeEach
    void setUp() {
        requestHashCalculator = new RequestHashCalculator();
        createOrderService = new CreateOrderService(
                orderRepository,
                idempotencyRepository,
                outboxRepository,
                requestHashCalculator,
                jsonSerializer,
                CLOCK
        );
    }

    @Test
    void shouldCreateOrderSuccessfullyWhenNewIdempotencyKey() {
        UUID key = UUID.randomUUID();
        CreateOrderCommand command = command(key);

        stubOrderSave();
        when(jsonSerializer.serialize(any())).thenReturn(SNAPSHOT);

        CreateOrderResult result = createOrderService.create(command);

        assertNotNull(result);
        assertEquals(ORDER_ID, result.id());
        assertEquals(CUSTOMER_ID, result.customerId());
        assertEquals(AMOUNT, result.totalAmount());
        assertEquals(new OrderStatus.Pending(), result.status());
        assertEquals(FIXED_TIME, result.createdAt());
        assertEquals(FIXED_TIME, result.lastModifiedAt());
        assertEquals(1, result.items().size());
        assertEquals(UNIT_PRICE, result.items().getFirst().unitPrice());
        assertEquals(QUANTITY, result.items().getFirst().quantity());

        verify(idempotencyRepository)
                .reserve(eq(CUSTOMER_ID), eq(key), any(RequestHash.class));
        verify(orderRepository).saveOrder(any(Order.class));
        verify(outboxRepository).save(any(OutboxMessage.class));
        verify(idempotencyRepository)
                .complete(CUSTOMER_ID, key, ORDER_ID, SNAPSHOT);
    }

    @Test
    void shouldReturnCachedResultWhenDuplicateKeyWithMatchingHash() {
        UUID key = UUID.randomUUID();
        CreateOrderCommand command = command(key);
        RequestHash hash = requestHashCalculator.calculate(command);

        stubDuplicateKey(key);
        when(idempotencyRepository.find(CUSTOMER_ID, key))
                .thenReturn(Optional.of(completedRecord(key, hash)));

        CreateOrderResult expected = result();
        when(jsonSerializer.deserialize(SNAPSHOT, CreateOrderResult.class))
                .thenReturn(expected);

        CreateOrderResult actual = createOrderService.create(command);

        assertEquals(expected, actual);
        verify(orderRepository, never()).saveOrder(any());
        verify(outboxRepository, never()).save(any());
        verify(idempotencyRepository, never()).complete(any(), any(), any(), any());
    }

    @Test
    void shouldThrowConflictExceptionWhenDuplicateKeyWithMismatchedHash() {
        UUID key = UUID.randomUUID();
        CreateOrderCommand command = command(key);
        RequestHash differentHash = requestHashCalculator.calculate(
                new CreateOrderCommand(
                        CUSTOMER_ID,
                        List.of(new CreateOrderCommand.OrderItemCommand(1L, QUANTITY, new BigDecimal("200.00"))),
                        key
                )
        );

        stubDuplicateKey(key);
        when(idempotencyRepository.find(CUSTOMER_ID, key))
                .thenReturn(Optional.of(completedRecord(key, differentHash)));

        assertThrows(
                IdempotencyConflictException.class,
                () -> createOrderService.create(command)
        );

        verify(orderRepository, never()).saveOrder(any());
    }

    @Test
    void shouldThrowPersistenceExceptionWhenRecordNotFoundAfterDuplicateKey() {
        UUID key = UUID.randomUUID();
        stubDuplicateKey(key);
        when(idempotencyRepository.find(CUSTOMER_ID, key))
                .thenReturn(Optional.empty());

        assertThrows(
                io.github.mpsk.orderservice.application.exception.IdempotencyPersistenceException.class,
                () -> createOrderService.create(command(key))
        );

        verify(orderRepository, never()).saveOrder(any());
    }

    @Test
    void shouldThrowPersistenceExceptionWhenRecordIncompleteAfterDuplicateKey() {
        UUID key = UUID.randomUUID();
        CreateOrderCommand command = command(key);
        RequestHash hash = requestHashCalculator.calculate(command);

        stubDuplicateKey(key);
        when(idempotencyRepository.find(CUSTOMER_ID, key))
                .thenReturn(Optional.of(
                        IdempotencyRecord.reserve(CUSTOMER_ID, key, hash, FIXED_TIME)
                ));

        assertThrows(
                io.github.mpsk.orderservice.application.exception.IdempotencyPersistenceException.class,
                () -> createOrderService.create(command)
        );


        verify(orderRepository, never()).saveOrder(any());
    }

    @Test
    void shouldPropagateExceptionWhenOrderSaveFails() {
        UUID key = UUID.randomUUID();
        RuntimeException failure = new RuntimeException("DB Connection error");

        when(orderRepository.saveOrder(any(Order.class))).thenThrow(failure);

        RuntimeException actual = assertThrows(
                RuntimeException.class,
                () -> createOrderService.create(command(key))
        );

        assertSame(failure, actual);
        verify(idempotencyRepository).reserve(eq(CUSTOMER_ID), eq(key), any());
        verify(idempotencyRepository, never()).complete(any(), any(), any(), any());
    }

    @Test
    void shouldThrowExceptionWhenIdempotencyKeyIsNull() {
        CreateOrderCommand command = command(null);

        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(command)
        );

        verify(idempotencyRepository, never()).reserve(any(), any(), any());
        verify(orderRepository, never()).saveOrder(any());
    }

    @Test
    void shouldThrowWhenCommandIsNull() {
        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(null)
        );

        verifyNoInteractions(idempotencyRepository, orderRepository, outboxRepository, jsonSerializer);
    }

    @Test
    void shouldPropagateExceptionWhenReserveFailsUnexpectedly() {
        UUID key = UUID.randomUUID();
        RuntimeException failure = new RuntimeException("Reserve failed");

        doThrow(failure)
                .when(idempotencyRepository)
                .reserve(any(), any(), any());

        RuntimeException actual = assertThrows(
                RuntimeException.class,
                () -> createOrderService.create(command(key))
        );

        assertSame(failure, actual);
        verifyNoInteractions(orderRepository, outboxRepository, jsonSerializer);
        verify(idempotencyRepository, never())
                .complete(any(), any(), any(), any());
    }

    @Test
    void shouldPropagateExceptionWhenCompleteFails() {
        UUID key = UUID.randomUUID();
        stubOrderSave();
        when(jsonSerializer.serialize(any())).thenReturn(SNAPSHOT);

        RuntimeException failure = new RuntimeException("Complete failed");
        doThrow(failure).when(idempotencyRepository)
                .complete(CUSTOMER_ID, key, ORDER_ID, SNAPSHOT);

        RuntimeException actual = assertThrows(
                RuntimeException.class,
                () -> createOrderService.create(command(key))
        );

        assertSame(failure, actual);
        verify(orderRepository).saveOrder(any());
        verify(idempotencyRepository).complete(CUSTOMER_ID, key, ORDER_ID, SNAPSHOT);
    }

    @Test
    void shouldPropagateExceptionWhenSerializationFails() {
        UUID key = UUID.randomUUID();
        stubOrderSave();

        RuntimeException failure = new RuntimeException("Serialization failed");
        when(jsonSerializer.serialize(any())).thenThrow(failure);

        RuntimeException actual = assertThrows(
                RuntimeException.class,
                () -> createOrderService.create(command(key))
        );

        assertSame(failure, actual);
        verify(outboxRepository, never()).save(any());
        verify(idempotencyRepository, never()).complete(any(), any(), any(), any());
    }

    @Test
    void shouldPropagateExceptionWhenDeserializationFailsForDuplicateKey() {
        UUID key = UUID.randomUUID();
        CreateOrderCommand command = command(key);
        RequestHash hash = requestHashCalculator.calculate(command);

        stubDuplicateKey(key);
        when(idempotencyRepository.find(CUSTOMER_ID, key))
                .thenReturn(Optional.of(completedRecord(key, hash)));

        RuntimeException failure = new RuntimeException("Deserialization failed");
        when(jsonSerializer.deserialize(SNAPSHOT, CreateOrderResult.class))
                .thenThrow(failure);

        RuntimeException actual = assertThrows(
                RuntimeException.class,
                () -> createOrderService.create(command)
        );

        assertSame(failure, actual);
        verify(orderRepository, never()).saveOrder(any());
        verify(idempotencyRepository, never()).complete(any(), any(), any(), any());
    }

    @Test
    void shouldThrowWhenItemsIsEmpty() {
        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(
                        new CreateOrderCommand(CUSTOMER_ID, List.of(), UUID.randomUUID())
                )
        );
    }

    @Test
    void shouldThrowWhenItemProductIdIsInvalid() {
        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(
                        new CreateOrderCommand(
                                CUSTOMER_ID,
                                List.of(new CreateOrderCommand.OrderItemCommand(0L, QUANTITY, UNIT_PRICE)),
                                UUID.randomUUID()
                        )
                )
        );
    }

    @Test
    void shouldThrowWhenItemQuantityIsInvalid() {
        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(
                        new CreateOrderCommand(
                                CUSTOMER_ID,
                                List.of(new CreateOrderCommand.OrderItemCommand(1L, 0, UNIT_PRICE)),
                                UUID.randomUUID()
                        )
                )
        );
    }

    @Test
    void shouldThrowWhenItemUnitPriceIsInvalid() {
        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(
                        new CreateOrderCommand(
                                CUSTOMER_ID,
                                List.of(new CreateOrderCommand.OrderItemCommand(1L, QUANTITY, BigDecimal.ZERO)),
                                UUID.randomUUID()
                        )
                )
        );
    }

    @Test
    void shouldThrowWhenItemsIsNull() {
        assertThrows(
                IdempotencyDomainException.class,
                () -> createOrderService.create(
                        new CreateOrderCommand(CUSTOMER_ID, null, UUID.randomUUID())
                )
        );
    }

    @Test
    void shouldUseFixedClockForCreatedOrderTimestamps() {
        UUID key = UUID.randomUUID();
        stubOrderSave();
        when(jsonSerializer.serialize(any())).thenReturn(SNAPSHOT);

        CreateOrderResult result = createOrderService.create(command(key));

        assertEquals(FIXED_TIME, result.createdAt());
        assertEquals(FIXED_TIME, result.lastModifiedAt());
    }

    private CreateOrderCommand command(UUID key) {
        return new CreateOrderCommand(
                CUSTOMER_ID,
                List.of(new CreateOrderCommand.OrderItemCommand(1L, QUANTITY, UNIT_PRICE)),
                key
        );
    }

    private void stubOrderSave() {
        when(orderRepository.saveOrder(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            return order.assignId(ORDER_ID);
        });
    }

    private void stubDuplicateKey(UUID key) {
        doThrow(new IdempotencyKeyAlreadyExistsException("Key exists", null))
                .when(idempotencyRepository)
                .reserve(eq(CUSTOMER_ID), eq(key), any(RequestHash.class));
    }

    private IdempotencyRecord completedRecord(UUID key, RequestHash hash) {
        return IdempotencyRecord.reconstitute(
                CUSTOMER_ID, key, hash, ORDER_ID, SNAPSHOT, FIXED_TIME
        );
    }

    private CreateOrderResult result() {
        return new CreateOrderResult(
                ORDER_ID,
                CUSTOMER_ID,
                new OrderStatus.Pending(),
                AMOUNT,
                FIXED_TIME,
                FIXED_TIME,
                List.of(new CreateOrderResult.OrderItemResult(1L, QUANTITY, UNIT_PRICE, AMOUNT))
        );
    }
}