package io.github.mpsk.orderservice.application.service.outbox;

import io.github.mpsk.orderservice.application.model.config.OutboxPublisherSettings;
import io.github.mpsk.orderservice.application.port.out.MessagePublisher;
import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.domain.model.OutboxMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxPublisherServiceTest {

    private static final String OWNER = "instance-a";

    @Mock
    private OutboxRepository outboxRepository;

    @Mock
    private MessagePublisher messagePublisher;

    private OutboxPublisherService service;

    @BeforeEach
    void setUp() {
        OutboxPublisherSettings settings = new OutboxPublisherSettings(
                10, 30, 3, 2, OWNER);
        service = new OutboxPublisherService(outboxRepository, messagePublisher, settings);
    }

    @Test
    void shouldPublishClaimedMessagesAndMarkThemPublished() {
        OutboxMessage first = pending(1L, "m-1");
        OutboxMessage second = pending(2L, "m-2");
        when(outboxRepository.claimPending(eq(10), eq(OWNER), eq(Duration.ofSeconds(30))))
                .thenReturn(List.of(first, second));

        int published = service.publishPendingBatch();

        assertEquals(2, published);
        verify(messagePublisher).publish(first);
        verify(messagePublisher).publish(second);
        verify(outboxRepository).markPublished(1L);
        verify(outboxRepository).markPublished(2L);
        verify(outboxRepository, never()).markRetry(any(), any(), anyInt(), any());
        verify(outboxRepository, never()).markFailed(any(), any());
    }

    @Test
    void shouldDoNothingWhenNoMessagesAreDue() {
        when(outboxRepository.claimPending(anyInt(), eq(OWNER), any(Duration.class)))
                .thenReturn(List.of());

        int published = service.publishPendingBatch();

        assertEquals(0, published);
        verifyNoInteractions(messagePublisher);
    }

    @Test
    void shouldScheduleRetryWithBackoffWhenPublishFails() {
        OutboxMessage message = pending(5L, "m-5");
        when(outboxRepository.claimPending(anyInt(), eq(OWNER), any(Duration.class)))
                .thenReturn(List.of(message));
        doThrow(new RuntimeException("broker unavailable")).when(messagePublisher).publish(message);

        int published = service.publishPendingBatch();

        assertEquals(0, published);
        ArgumentCaptor<ZonedDateTime> nextRetryCaptor = ArgumentCaptor.forClass(ZonedDateTime.class);
        verify(outboxRepository).markRetry(eq(5L), contains("broker unavailable"), eq(1), nextRetryCaptor.capture());
        verify(outboxRepository, never()).markPublished(any());
        assertTrue(nextRetryCaptor.getValue().isAfter(ZonedDateTime.now()));
    }

    @Test
    void shouldMarkDeadLetterWhenRetryBudgetIsExhausted() {
        OutboxMessage message = new OutboxMessage(
                7L, "m-7", "OrderCreated", "order.events.v1", "{}",
                OutboxMessage.OutboxStatus.RETRYING,
                ZonedDateTime.now(), ZonedDateTime.now(), null, null,
                3, null, null, null);
        when(outboxRepository.claimPending(anyInt(), eq(OWNER), any(Duration.class)))
                .thenReturn(List.of(message));
        doThrow(new RuntimeException("still down")).when(messagePublisher).publish(message);

        int published = service.publishPendingBatch();

        assertEquals(0, published);
        verify(outboxRepository).markDeadLetter(eq(7L), contains("still down"));
        verify(outboxRepository, never()).markRetry(any(), any(), anyInt(), any());
    }

    private static OutboxMessage pending(Long id, String messageId) {
        return new OutboxMessage(
                id, messageId, "OrderCreated", "order.events.v1", "{}",
                OutboxMessage.OutboxStatus.PENDING,
                ZonedDateTime.now(), ZonedDateTime.now(), null, null,
                0, null, null, null);
    }
}
