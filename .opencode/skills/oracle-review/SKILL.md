---
name: oracle-review
description: Checklist and rules for reviewing Oracle schemas, Flyway migrations, row locking, and outbox/inbox tables in OrderFlow.
---

# Oracle Review Skill

When reviewing database changes in OrderFlow, verify:
1. **Schema Isolation**: Each service uses its own schema/user (`AUTH_SCHEMA`, `ORDER_SCHEMA`, `INVENTORY_SCHEMA`, `PAYMENT_SCHEMA`) without cross-schema coupling.
2. **Flyway Hygiene**: Migrations are versioned (`V...__*.sql`), idempotent/repeatable where appropriate, and compatible with Oracle syntax.
3. **Data Types & Constraints**: Monetary amounts use exact numeric/decimal precision; idempotency keys, operation IDs, and inbox `(consumer_group, message_id)` enforce database uniqueness constraints.
4. **Concurrency & Locking**: Multi-item inventory reservation uses explicit row locking (`SELECT ... FOR UPDATE`) and prevents negative stock.
5. **Outbox / Inbox Atomicity**: Business writes and outbox records commit in the same local transaction; inbox deduplication occurs within the local transaction.