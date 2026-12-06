# OrderFlow

> Educational microservices e-commerce project built with Java 25 and Spring Boot. The project is developed incrementally to demonstrate reliable distributed workflows, database isolation, idempotency, messaging, and recovery—not to claim production-grade guarantees.

## Table of contents

- [Overview](#overview)
- [Architecture and service ownership](#architecture-and-service-ownership)
- [Technology stack](#technology-stack)
- [Functional requirements](#functional-requirements)
- [HTTP API](#http-api)
- [Messaging contracts](#messaging-contracts)
- [Order lifecycle and Saga](#order-lifecycle-and-saga)
- [Reliable messaging](#reliable-messaging)
- [Concurrency and multiple instances](#concurrency-and-multiple-instances)
- [Redis usage](#redis-usage)
- [Security](#security)
- [Non-functional requirements](#non-functional-requirements)
- [Acceptance and failure tests](#acceptance-and-failure-tests)
- [Implementation roadmap](#implementation-roadmap)
- [Definition of Done](#definition-of-done)
- [Open decisions](#open-decisions)
- [Known limitations](#known-limitations)
- [References](#references)

## Overview

OrderFlow is a learning project for implementing an order-processing workflow across independently deployable services. It starts with a small HTTP application and introduces infrastructure only when a concrete engineering problem requires it.

The target system supports:

- User registration, authentication, and refresh-token rotation.
- Product and inventory management.
- Idempotent order submission.
- Asynchronous payment and inventory coordination.
- Saga orchestration and compensating actions.
- Reliable message publication and consumption using Outbox and Inbox patterns.
- Multi-instance concurrency and recovery testing.
- Operational visibility into stuck workflows and failed messages.

**Design principle:** build each capability in a verifiable stage. Do not deploy the full target architecture before understanding the failure modes it is intended to address.

## Architecture and service ownership

### Services and data ownership

| Service | Responsibilities | Owned data |
|---|---|---|
| `auth-service` | Registration, authentication, authorization identity data, refresh-session lifecycle; JWT issuer | Users, roles, password hashes, refresh-token hashes/sessions |
| `order-service` | Order API, idempotency, Saga orchestration | Orders, order items, idempotency records, Saga state, Inbox, Outbox |
| `inventory-service` | Product catalog and inventory operations; catalog owner in this iteration | Products, prices, stock, reservations, Inbox, Outbox |
| `payment-service` | Simulated payment processing and refunds | Payment attempts, outcomes, refunds, Inbox, Outbox |
| `api-gateway` | HTTP entry point, routing, rate limiting, token validation | No business database |

### Boundary rules

- Each service owns a dedicated Oracle account and schema.
- A service must not read or write another service's tables directly.
- Cross-schema foreign keys and shared database transactions are prohibited.
- Multiple instances of the same service use that service's schema.
- Inter-service communication uses versioned HTTP APIs or message contracts.
- A shared Oracle Free container may host the schemas for this local lab; this does not imply shared ownership.

## Technology stack

| Technology | Purpose | Introduced |
|---|---|---|
| Java 25, Spring Boot 4.x, Maven | Runtime, application framework, dependency management, HTTP and dependency injection | Start |
| Docker Compose | Repeatable local environment, internal networking, persistent volumes, multi-instance runs | First database stage |
| Oracle AI Database Free 26ai | Durable transactions, row locking, constraints, and realistic concurrency tests | Order persistence |
| JDBC / JPA / Flyway | Database access, transaction control, and schema migrations | Order persistence |
| Spring Security / JWT | Authentication and authorization across services | API security stage |
| Redis | Shared cache, rate limiting, and short-lived data | After basic APIs |
| Apache Kafka (KRaft) | Durable asynchronous communication between services | After service boundaries |
| Outbox / Inbox | Close the database-to-message dual-write gap and deduplicate consumption | After Kafka failure experiments |
| Saga orchestration | Coordinate local transactions and compensating business actions | After reliable messaging |
| JUnit / Testcontainers / Actuator | Automated verification, real infrastructure tests, and health/metrics | Incrementally |

### Local resource assumptions

Oracle Free is constrained by its documented resource limits. The lab targets one Oracle container with separate schemas to keep local resource usage manageable. Kafka initially runs as a single broker; this is suitable for learning but does **not** provide broker-failure tolerance.

Verify current Oracle Free limits and image requirements against the official documentation before setup. Limits and image instructions may change.

## Functional requirements

| ID | Requirement | Acceptance criterion |
|---|---|---|
| FR-01 | Register and authenticate users | Username is unique; password is hashed; valid credentials authenticate; invalid credentials are rejected |
| FR-02 | Refresh and logout | Refresh tokens rotate and can be revoked; a consumed token cannot be reused |
| FR-03 | Manage catalog and stock | Administrators can create products and adjust stock; ordinary customers cannot perform administrative changes |
| FR-04 | Submit orders | A valid request and idempotency key create one durable `PENDING` order; HTTP `202` means accepted, not completed |
| FR-05 | Read order status | A customer can view their order, amount, and items; another customer's order is not disclosed |
| FR-06 | Reserve and release stock | Insufficient stock rejects the entire reservation; repeated release/commit does not apply the effect twice |
| FR-07 | Simulate payments | Success, definitive failure, and unknown outcomes can be created and queried; each financial operation has a stable identifier |
| FR-08 | Coordinate order workflow | Saga state is persisted; final transitions require their prerequisites; processing resumes after restart |
| FR-09 | Compensate failures | Definitive payment failure releases stock; a successful payment that cannot be finalized triggers refund and appropriate stock compensation |
| FR-10 | Operate and recover | Operators can inspect stuck Sagas, failed messages, reasons, attempts, and recovery actions |

## HTTP API

| Endpoint | Request / behavior | Expected result |
|---|---|---|
| `POST /auth/register` | Username and password | `201`; duplicate username `409` |
| `POST /auth/login` | Credentials | `200`; invalid credentials `401` |
| `POST /auth/refresh` | Refresh token | Rotated token/session |
| `POST /auth/logout` | Refresh token/session | Session revoked |
| `GET /products` | Paginated catalog query | `200`; display price and product data |
| `POST /admin/products` | Create product; administrator role | `201` or validation error |
| `POST /admin/stock-adjustments` | Increase stock; administrator role | `201` or validation error |
| `POST /orders` | JWT, `Idempotency-Key`, product IDs and quantities | `202` with order ID and status; same key with different request `409` |
| `GET /orders/{id}` | JWT and order ID | `200`; unknown or non-owned order `404` |
| `GET /orders` | JWT and pagination | Only the authenticated customer's orders |

## Messaging contracts

A **command** requests an action from a service. An **event** records an outcome or fact.

| Sender → receiver | Command | Result event |
|---|---|---|
| Order → Inventory | `ReserveStock` | `StockReserved` / `StockRejected` |
| Order → Payment | `ProcessPayment` | `PaymentSucceeded` / `PaymentFailed` / `PaymentUnknown` |
| Order → Inventory | `CommitStock` | `StockCommitted` / `StockCommitRejected` |
| Order → Inventory | `ReleaseStock` | `StockReleased` / compensation-failure event |
| Order → Payment | `RefundPayment` | `PaymentRefunded` / refund-failure event |

### Suggested topics

- `inventory.commands.v1`
- `inventory.events.v1`
- `payment.commands.v1`
- `payment.events.v1`
- `order.events.v1` (optional publication of order lifecycle events)

### Message envelope

Every message should carry, at minimum:

- `messageId`
- `messageType`
- `schemaVersion`
- `orderId`
- `sagaId`
- `correlationId`
- `causationId`
- `occurredAt` or `createdAt`
- `payload`

Use `orderId` as the Kafka key for order-scoped messages where per-order partition ordering is useful. Kafka ordering is guaranteed only within a partition, not across topics or the entire system.

## Order lifecycle and Saga

`order-service` is the Saga orchestrator. Each participating service commits its own local transaction. Compensation is a business operation, not a global database rollback.

### Happy path

1. Persist the order as `PENDING`.
2. Request stock reservation; move to `RESERVING`.
3. On reservation success, request payment; move to `PAYING`.
4. On definitive payment success, begin finalization; move to `FINALIZING`.
5. Commit stock consumption and confirm the order; move to `CONFIRMED`.

### Failure and compensation

1. Stock is reserved.
2. Payment definitively fails.
3. Saga enters `COMPENSATING`.
4. Send a release-stock command.
5. After confirmed release, mark the order `CANCELLED`.

If payment succeeded but order finalization cannot be completed, the workflow must refund the payment and reconcile stock according to its actual state. Do not mark the order cancelled until required compensations are confirmed.

### Order states

| State | Meaning |
|---|---|
| `PENDING` / `RESERVING` | Order accepted; reservation outcome pending |
| `PAYING` | Reservation exists; payment outcome pending |
| `FINALIZING` | Payment succeeded; stock finalization is incomplete |
| `COMPENSATING` | One or more compensating actions are in progress |
| `REQUIRES_REVIEW` | Outcome is ambiguous or automated recovery is insufficient; pending actions and prior state are retained |
| `CONFIRMED` / `CANCELLED` | Terminal states reached only after required invariants are satisfied |

Persist each stage deadline in Oracle. For the lab, inspect a stage after 30 seconds without a response. A timeout is not proof of failure: query the operation using its stable ID and apply bounded retries. Never assume a payment failed merely because its response timed out.

## Reliable messaging

### REL-01 — Transactional Outbox

The business change and its Outbox record must be committed in one local Oracle transaction. A separate publisher sends committed records to Kafka.

- A rollback must not leave a publishable Outbox record.
- Store message ID, type, payload, creation time, status, retry count, next-attempt time, and lease/recovery metadata.
- In multi-instance publishing, claim rows atomically using database locking and a recoverable lease.
- Mark a message published only after Kafka acknowledges it.
- A crash after Kafka acknowledgement but before the database status update can cause republishing. This is expected and must be safe.

### REL-02 — Transactional Inbox

Within one local transaction, the consumer must:

1. Insert the message ID into Inbox under a suitable unique constraint.
2. Apply the business change.
3. Write any response/event to Outbox.

Commit the Kafka offset only after the database transaction succeeds. A duplicate already processed message is acknowledged without repeating its business effect.

Inbox deduplication is not sufficient by itself: two different message IDs can request the same reservation or payment. Business-level idempotency is also required. Retention must cover the supported replay window.

### REL-03 — Retry and dead-letter handling

- Retry transient infrastructure failures with bounded attempts and backoff.
- A valid business rejection (for example, insufficient stock) is a normal result, not a poison message.
- Malformed or permanently unprocessable messages go to a Dead Letter Topic (DLT) according to policy.
- Commit the source offset only after durable DLT publication.
- DLT handling does not resolve or compensate the associated Saga automatically.

### REL-04 — Ordering and replay

- Kafka ordering is partition-scoped.
- Saga state, operation IDs, and stage/version checks reject invalid transitions and late events.
- Replay must be traceable and must not duplicate business effects.

**Target guarantee:** at-least-once delivery under the lab's stated assumptions, with effectively-once business effects for operations designed to be idempotent. No end-to-end exactly-once claim is made across Oracle, Kafka, and an external payment provider.

## Concurrency and multiple instances

| ID | Requirement |
|---|---|
| CON-01 | With stock 10, 50 concurrent requests for the same product must never reserve or consume more than 10 units |
| CON-02 | Concurrent requests using the same idempotency key across two Order instances create one order; Oracle enforces uniqueness |
| CON-03 | Instances of one logical consumer use the same Consumer Group; use at least three partitions to demonstrate distribution across two instances |
| CON-04 | Concurrent Outbox publishers and timeout workers must not create duplicate effects; abandoned leases are recoverable |
| CON-05 | Oracle transactions and constraints protect stock invariants; Redis locks are not a substitute |

## Redis usage

| Use case | Required behavior | Redis outage behavior |
|---|---|---|
| Catalog Cache-Aside | Read cache; on miss read Oracle and cache with a 60-second lab TTL; price changes invalidate/update cache | Fall back to Oracle with load protection; cached price is never authoritative for payment or stock |
| Shared rate limiting | Example: 30 order submissions per user per minute; atomic counter shared across Gateway instances; return `429` over limit | Fail closed with `503` on order submission and login; read endpoints may use a separately defined policy |
| Short-lived security data | Optional session/revocation cache; never store raw passwords, private keys, or raw refresh tokens | Consult Oracle; reject sensitive operations if the authoritative session store cannot be reached |

The cache exercises Hit/Miss, TTL, invalidation, and stale-data behavior. Multiple instances demonstrate why JVM-local state and `synchronized` do not coordinate across processes.

## Security

| ID | Requirement |
|---|---|
| SEC-01 | Spring Security and asymmetric JWT signing. Validate signature, allowed algorithm, expiration, issuer, and audience at Gateway and protected services. Private signing key stays in Auth; distribute public keys through a trusted mechanism |
| SEC-02 | Lab access-token lifetime: 15 minutes. Refresh tokens are random, hashed at rest, rotatable, and revocable; lab lifetime: 7 days. Logout revokes refresh session. Access tokens remain valid until expiry unless immediate revocation is implemented |
| SEC-03 | Hash passwords using an appropriate algorithm such as BCrypt or Argon2. Never log tokens, passwords, or secrets. Enforce roles and order ownership server-side. Use `401` for invalid authentication, `403` for insufficient authority, and `404` where ownership-sensitive resource concealment is part of the API contract |
| SEC-04 | Keep Oracle, Kafka, and Redis on an internal Docker network; expose development ports only on localhost. Production requires TLS, secret management, infrastructure authentication, Kafka ACLs, and restricted operational access |

## Non-functional requirements

| ID | Requirement |
|---|---|
| NFR-01 | Under normal lab conditions, order submission depends only on local acceptance work and a valid price snapshot; it must not wait for the full Saga. Target p95 below 500 ms after warm-up at 10 concurrent requests |
| NFR-02 | In a normal run, 95% of accepted orders reach a terminal state within 10 seconds. Exclude intentional outages; record workload, sample size, and timing |
| NFR-03 | Oracle and Kafka data persist on Docker volumes. Restarting services or containers without deleting volumes must not lose accepted orders. Full-volume loss requires a separate backup/recovery design |
| NFR-04 | Expose health/readiness, structured logs with `orderId` and `correlationId`, instance identity, oldest unpublished Outbox age, retries/DLT counts, Kafka lag, and pending Sagas. Kafka outage alone need not make an Outbox-backed order-acceptance endpoint unready |
| NFR-05 | Use versioned migrations per schema; do not destructively create/drop tables at startup. Test Oracle locking, constraints, and transaction behavior on Oracle—not H2 |

These numbers are local experiment targets, not contractual SLAs.

## Acceptance and failure tests

Run each scenario with known initial data and inspect Oracle, Kafka, Redis, and logs. HTTP status alone is not sufficient evidence.

| ID | Scenario | Expected result |
|---|---|---|
| AT-01 (FR-04–08) | Product stock 10, price 100; order 2 units; payment succeeds | `CONFIRMED`, total 200, available stock 8, one successful payment, no active reservation |
| AT-02 (FR-06) | Multi-item order where one item has insufficient stock | Entire reservation rejected; no partial reservation; no payment; order `CANCELLED` |
| AT-03 (FR-09) | Stock 10; reserve 2; definitive payment failure | After compensation, stock 10 and order `CANCELLED`; no successful charge |
| AT-04 (REL-01) | Kafka unavailable before order submission | If local acceptance dependencies are healthy, order and Outbox commit; workflow resumes when Kafka returns |
| AT-05 (REL-01) | Inject failure after business mutation but before local commit | Order and Outbox both roll back; no corresponding message is published |
| AT-06 (REL-01/02) | Publisher crashes after Kafka ACK but before marking Outbox published | Duplicate publication may occur; only one business effect |
| AT-07 (REL-02) | Consumer crashes after Oracle commit but before offset commit | Redelivery occurs; Inbox/idempotency prevent duplicate effect |
| AT-08 (CON-01/02) | 50 concurrent requests against stock 10; same key sent to two instances | At most 10 units succeed; no negative stock; one order per idempotency key |
| AT-09 (CON-03/04) | Stop one of two instances during processing | Rebalance and recovery; healthy instance proceeds; no duplicate business effect |
| AT-10 (REL-03/04) | Malformed message and late event after terminal state | Malformed message reaches DLT with alert/replay trail; late event causes no invalid transition |
| AT-11 (FR-08) | Payment succeeds but response is lost; restart Order | No second charge; query using stable operation ID; Saga resumes or enters controlled review |
| AT-12 (FR-09) | Payment succeeded; stock finalization definitively impossible; first refund attempt is interrupted | Remain compensating/reviewing; after recovery exactly one refund and stock reconciliation; then cancel |
| AT-13 (SEC-01–03) | Tampered/expired JWT, insufficient role, access to another user's order | Contractual `401`/`403`/`404`; no data disclosure or mutation |
| AT-14 (Redis/CON) | Cache hit/miss, price update, TTL, Redis outage, requests through two Gateway instances | Correct authoritative price; fail-closed rate-limited paths; shared counter when Redis is healthy |
| AT-15 (NFR-01–04) | Load test, restart containers without deleting volumes, inspect metrics | Record p95 and Saga duration; data persists and pending work recovers; document hardware limits |

## Implementation roadmap

Do not implement the target architecture in one pass. Each stage begins with a specific problem and ends with a demonstrable artifact.

| Stage | Focus and deliverable | Exit criterion |
|---|---|---|
| 01 — Bootstrap | Order Service in IntelliJ, Java 25, Maven; understand project structure, startup, and DI | App starts without database and exposes a simple HTTP endpoint |
| 02 — Oracle | Compose, volume, schema, JDBC, migrations, JPA; basic order persistence | Durable write and observable rollback |
| 03 — Domain | Order/items, validation, errors, amount rules, unit tests | Valid orders persist and invalid input is rejected |
| 04 — Security | Auth Service, Spring Security, authentication vs authorization, JWT | Login, refresh, roles, and ownership are tested |
| 05 — Service boundaries | Inventory and Payment services, separate schemas, contracts, authoritative pricing | Independent reservation and simulated payment |
| 06 — Redis | Cache-Aside, TTL, invalidation, then shared rate limiting | Hit/Miss, stale data, and outage behavior are reproducible |
| 07 — Kafka | Broker, producer/consumer, topics, partitions, keys, groups, offsets | Real message flow; duplicate delivery and group distribution demonstrated |
| 08 — Outbox | Reproduce dual-write failure; atomic message record, publisher, recovery | AT-04, AT-05, and publication portion of AT-06 pass |
| 09 — Inbox | Reproduce duplicate processing; atomic deduplication and business idempotency | AT-06 and AT-07 pass without duplicate effects |
| 10 — Saga | State machine, orchestration, compensation, timeout, unknown/late responses | AT-01–AT-03 and AT-11–AT-12 pass |
| 11 — Scale | Gateway, load balancing, two Order/Inventory instances, Oracle concurrency, Kafka rebalance | AT-08, AT-09, and AT-14 pass without JVM-local coordination |
| 12 — Delivery | Retry/DLT, observability, integration tests, full Compose workflow | AT-01–AT-15 executed; results and known defects documented |

### Current starting point

Java 25 and IntelliJ are ready. The first deliverable is **Order Service plus one test endpoint**. Oracle, Redis, Kafka, JWT, and full schema design are intentionally deferred until their respective stages.

## Definition of Done

- [ ] Services, migrations, and Compose configuration are documented in one repository.
- [ ] Fresh-environment setup and required environment variables are documented in `README`.
- [ ] API and message contracts are versioned; a request collection or equivalent test harness is included.
- [ ] AT-01 through AT-15 have recorded outcomes or explicitly documented defects.
- [ ] Two instances and stopping/recovering one instance have been demonstrated.
- [ ] Stock, payment, compensation, and idempotency invariants are verified against Oracle data.
- [ ] The developer can explain each technology's purpose, a simpler alternative, and its limitations.

## Open decisions

### Proposed baseline

- Four core services plus Gateway.
- One Oracle Free instance with isolated schemas.
- One local Kafka broker.
- Saga orchestration.
- Simulated payment provider.
- Local measurable performance targets.

### To decide

- Exact dependency versions and compatibility matrix.
- CPU/RAM architecture and available memory.
- Load-balancing approach.
- Detailed SQL and class design.

This document is a requirements and architecture outline, not a detailed implementation design or a production security/capacity assessment.

## Known limitations

| Limitation | Scope |
|---|---|
| Oracle Free | Resource limits depend on the current Free offering and deployment mode; verify official documentation |
| Single Kafka broker | Local learning only; no broker-loss tolerance |
| End-to-end exactly-once | Not claimed across Oracle, Kafka, and payment provider |
| Disk/broker loss | Complete disk or local broker loss is outside the lab's durability guarantee |
| Performance targets | p95 and Saga-duration goals are laptop experiments, not production SLAs |

## References

- [Oracle AI Database Free](https://www.oracle.com/database/free/)
- [Oracle Database Free — Get Started](https://www.oracle.com/database/free/get-started/)
- [Spring Boot System Requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [Apache Kafka 4.3 Design](https://kafka.apache.org/43/design/design/)

References support technology selection and infrastructure guarantees. Business rules, contracts, and acceptance criteria are proposed specifically for OrderFlow.

---

<div align="center">

**ORDERFLOW** · Requirements & Architecture · Version 1.0

</div>
