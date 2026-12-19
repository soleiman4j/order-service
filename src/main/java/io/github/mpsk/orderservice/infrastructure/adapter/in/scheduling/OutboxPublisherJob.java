package io.github.mpsk.orderservice.infrastructure.adapter.in.scheduling;

import io.github.mpsk.orderservice.application.port.out.OutboxRepository;
import io.github.mpsk.orderservice.application.service.outbox.OutboxPublisherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Periodic trigger that drives outbox publishing. Overlapping executions on
 * the same instance are prevented by an in-process guard; across instances
 * safety is provided by the row lease in the repository.
 */
@Component
public class OutboxPublisherJob {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherJob.class);

    private final OutboxPublisherService outboxPublisherService;
    private final OutboxRepository outboxRepository;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public OutboxPublisherJob(OutboxPublisherService outboxPublisherService, OutboxRepository outboxRepository) {
        this.outboxPublisherService = outboxPublisherService;
        this.outboxRepository = outboxRepository;
    }

    @Scheduled(fixedDelayString = "${order.outbox.publisher.poll-interval-ms:1000}")
    public void publishDueMessages() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        try {
            int published = outboxPublisherService.publishPendingBatch();
            if (published > 0) {
                log.debug("Outbox publisher batch completed, published={}", published);
            }
        } catch (RuntimeException ex) {
            log.error("Outbox publisher batch failed", ex);
        } finally {
            running.set(false);
        }
    }

    /**
     * Reclaims expired leases from crashed or stuck workers.
     * Runs less frequently than publishing to avoid contention.
     */
    @Scheduled(fixedDelayString = "${order.outbox.publisher.reclaim-interval-ms:30000}")
    public void reclaimExpiredLeases() {
        int reclaimed = outboxRepository.reclaimExpiredLeases();
        if (reclaimed > 0) {
            log.info("Reclaimed {} expired outbox leases", reclaimed);
        }
    }
}
