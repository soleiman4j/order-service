package io.github.mpsk.orderservice.application.service.inbox;

import io.github.mpsk.orderservice.application.exception.InboxMessageInProgressException;
import io.github.mpsk.orderservice.application.port.out.InboxRepository;
import io.github.mpsk.orderservice.domain.model.InboxMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InboxProcessingServiceTest {

    private static final String CONSUMER = "inventory-consumer";
    private static final String MESSAGE_ID = "msg-1";

    @Mock
    private InboxRepository inboxRepository;

    private InboxProcessingService service;

    @BeforeEach
    void setUp() {
        service = new InboxProcessingService(inboxRepository);
    }

    @Test
    void shouldProcessNewMessageAndMarkItProcessed() {
        when(inboxRepository.tryRecord(CONSUMER, MESSAGE_ID, "OrderCreated", "{}"))
                .thenReturn(true);
        when(inboxRepository.find(CONSUMER, MESSAGE_ID))
                .thenReturn(Optional.of(unprocessed(9L)));
        AtomicInteger calls = new AtomicInteger();

        Optional<String> result = service.process(
                CONSUMER, MESSAGE_ID, "OrderCreated", "{}",
                msg -> { calls.incrementAndGet(); return "handled:" + msg.id(); });

        assertTrue(result.isPresent());
        assertEquals("handled:9", result.get());
        assertEquals(1, calls.get());
        verify(inboxRepository).markProcessed(9L);
    }

    @Test
    void shouldSkipHandlerForAlreadyProcessedDuplicate() {
        when(inboxRepository.tryRecord(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(false);
        when(inboxRepository.find(CONSUMER, MESSAGE_ID))
                .thenReturn(Optional.of(processed(9L)));
        AtomicInteger calls = new AtomicInteger();

        Optional<String> result = service.process(
                CONSUMER, MESSAGE_ID, "OrderCreated", "{}",
                msg -> { calls.incrementAndGet(); return "should-not-run"; });

        assertTrue(result.isEmpty());
        assertEquals(0, calls.get());
        verify(inboxRepository, never()).markProcessed(any());
    }

    @Test
    void shouldRejectWhenDuplicateIsStillInProgress() {
        when(inboxRepository.tryRecord(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(false);
        when(inboxRepository.find(CONSUMER, MESSAGE_ID))
                .thenReturn(Optional.of(unprocessed(9L)));

        assertThrows(InboxMessageInProgressException.class, () ->
                service.process(CONSUMER, MESSAGE_ID, "OrderCreated", "{}", msg -> "x"));

        verify(inboxRepository, never()).markProcessed(any());
    }

    private static InboxMessage unprocessed(Long id) {
        return new InboxMessage(
                id, CONSUMER, MESSAGE_ID, "OrderCreated", "{}",
                null, ZonedDateTime.now(), null);
    }

    private static InboxMessage processed(Long id) {
        return new InboxMessage(
                id, CONSUMER, MESSAGE_ID, "OrderCreated", "{}",
                ZonedDateTime.now(), ZonedDateTime.now(), null);
    }
}
