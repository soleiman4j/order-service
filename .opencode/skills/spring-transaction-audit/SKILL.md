---
name: spring-transaction-audit
description: Audit rules for Spring @Transactional boundaries, proxy self-invocation, rollbacks, and async/messaging handoffs.
---

# Spring Transaction Audit Skill

When reviewing Spring / Spring Boot transactional code, check:
1. **Proxy & Self-Invocation**: Ensure `@Transactional` methods are invoked through Spring proxies rather than internal `this.` calls that bypass transaction advice.
2. **Transaction Scope**: Keep transactions focused on local DB work; avoid long network calls, payment provider waits, or Kafka publishes inside open DB transactions unless using outbox patterns.
3. **Rollback Semantics**: Verify checked vs. unchecked exceptions and idempotency/compensation behavior on rollback.
4. **Async / HTTP 202 Flow**: Confirm order submission persists initial state and outbox/work cleanly before returning HTTP `202 Accepted`.