---
name: concurrency-review
description: Review guide for concurrent requests, idempotency races, saga state transitions, and consumer group scaling.
---

# Concurrency Review Skill

When reviewing concurrency and distributed state in OrderFlow, verify:
1. **Atomic Stock Reservation**: Concurrent requests against limited stock (e.g., 50 concurrent requests for 10 units) never overbook or produce negative inventory.
2. **Idempotency Under Race**: Concurrent duplicate requests with the same `Idempotency-Key` and identical payload produce one result; same key with a different payload returns `409 Conflict`.
3. **Saga & Timeout Safety**: Payment timeouts (`UNKNOWN`) trigger status inquiry rather than premature stock release; compensations/refunds remain idempotent across retries and restarts.
4. **Kafka & Rebalance Safety**: Consumer groups scale across partitions and handle crashes/rebalances without duplicate side effects.