# OrderFlow Modernization Plan — Java 25 / Spring Boot 4.2

## Current State Assessment

### Completed (Phases 01-03)
- ✅ Phase 01: Basic Spring Boot application with HTTP endpoint
- ✅ Phase 02: Oracle Database, Docker Compose, Flyway migrations (V1-V6), JDBC
- ✅ Phase 03: Domain model (Order, OrderItem), validation, idempotency, basic order creation

### Architecture Overview
- **Hexagonal/Clean Architecture**: Domain, Application, Infrastructure layers
- **Java 25**: Already configured, using records for DTOs/commands/results
- **Spring Boot 4.2.0**: WebMVC, JDBC, Security (OAuth2 Resource Server), Flyway
- **Database**: Oracle Free 23c, 6 migrations applied, HikariCP pool
- **Security**: JWT validation via Keycloak, stateless sessions

### Test Status
- **Unit tests**: 56 passing
- **Integration tests**: 2 failing (require Oracle/Keycloak infrastructure)

---

## Modernization Tasks

### Phase A: Foundation & Code Quality (Week 1)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-01 | **Sealed Types for Domain Events** | `OrderStatus`, `Order`, `OrderItem` | HIGH |
| MOD-02 | **Pattern Matching & Switch Expressions** | Status transitions, validation | HIGH |
| MOD-03 | **Text Blocks for SQL** | All SQL in JdbcTemplate | MEDIUM |
| MOD-04 | **Records for Immutable Domain Models** | Convert Order, OrderItem to records | HIGH |
| MOD-05 | **Sequenced Collections** | Order items, audit trails | MEDIUM |
| MOD-06 | **Exception Hierarchy Cleanup** | Domain vs Application exceptions | HIGH |
| MOD-07 | **Validation Consolidation** | Bean Validation + domain validation | MEDIUM |

### Phase B: Spring Boot Modernization (Week 1-2)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-08 | **ConfigurationProperties Binding** | Replace @Value with typed config | HIGH |
| MOD-09 | **Observability Stack** | Actuator, Micrometer, OpenTelemetry | HIGH |
| MOD-10 | **Structured Logging** | Logback with correlation IDs | MEDIUM |
| MOD-11 | **Virtual Threads Configuration** | Tomcat + JDBC virtual thread support | MEDIUM |
| MOD-12 | **Graceful Shutdown** | Spring Boot 3+ lifecycle | MEDIUM |
| MOD-13 | **Security Hardening** | JWT validation, CORS, CSRF review | HIGH |

### Phase C: Database & Persistence (Week 2)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-14 | **Outbox Pattern Implementation** | Transactional outbox table + publisher | CRITICAL |
| MOD-15 | **Inbox Pattern Implementation** | Idempotent message consumption | CRITICAL |
| MOD-16 | **Saga Orchestrator Foundation** | State machine, compensation | CRITICAL |
| MOD-17 | **Connection Pool Tuning** | HikariCP metrics, sizing | MEDIUM |
| MOD-18 | **Batch Operations** | Batch inserts for order items | LOW |
| MOD-19 | **Optimistic Locking** | Version column on orders | MEDIUM |

### Phase D: Messaging & Integration (Week 2-3)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-20 | **Kafka Producer/Consumer** | Spring Kafka, KRaft mode | HIGH |
| MOD-21 | **Contract-First Schemas** | Avro/Protobuf for commands/events | MEDIUM |
| MOD-22 | **DLT & Retry Policies** | Dead letter topics, backoff | MEDIUM |
| MOD-23 | **Consumer Groups & Partitions** | Multi-instance readiness | HIGH |

### Phase E: Cross-Cutting Concerns (Week 3)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-24 | **Distributed Tracing** | OpenTelemetry, W3C TraceContext | MEDIUM |
| MOD-25 | **Rate Limiting (Redis)** | Token bucket, distributed | MEDIUM |
| MOD-26 | **Cache-Aside (Redis)** | Catalog caching, TTL, invalidation | MEDIUM |
| MOD-27 | **Health/Readiness Probes** | Actuator, custom indicators | HIGH |
| MOD-28 | **API Documentation** | OpenAPI/Swagger generation | LOW |

### Phase F: Testing & Quality (Week 3-4)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-29 | **Testcontainers Integration** | Oracle, Kafka, Redis, Keycloak | CRITICAL |
| MOD-30 | **Contract Tests** | Spring Cloud Contract / Pact | MEDIUM |
| MOD-31 | **Concurrency Tests** | 50 concurrent requests, idempotency | HIGH |
| MOD-32 | **Chaos/Failure Tests** | Network partition, DB failure | MEDIUM |
| MOD-33 | **Performance Baselines** | JMH benchmarks, p95 latency | LOW |

### Phase G: Dependency & Build (Week 4)
| Task ID | Description | Scope | Priority |
|---------|-------------|-------|----------|
| MOD-34 | **Dependency Audit** | OWASP scan, version updates | HIGH |
| MOD-35 | **Maven Plugin Modernization** | Compiler, Surefire, Enforcer | MEDIUM |
| MOD-36 | **Docker Image Optimization** | Multi-stage, distroless, SBOM | MEDIUM |
| MOD-37 | **CI/CD Pipeline** | GitHub Actions, quality gates | MEDIUM |

---

## Execution Strategy

### Agent Assignment
- **Orchestrator**: Creates task briefs, reviews reports, manages dependencies
- **Implementer**: Executes MOD-XX-IMPL tasks
- **Tester**: Executes MOD-XX-TEST tasks with Testcontainers
- **Specialists**: Database-expert (MOD-14,15,17,18,19), Security-reviewer (MOD-13,25), Performance-reviewer (MOD-11,33), Devops-engineer (MOD-27,36,37)

### Task Dependencies
```
MOD-01..07 (Foundation) → MOD-08..13 (Spring Boot) → MOD-14..19 (Database) 
→ MOD-20..23 (Messaging) → MOD-24..28 (Cross-cutting) → MOD-29..33 (Testing) 
→ MOD-34..37 (Build/Deploy)
```

### Verification Gates
Each task must pass:
1. `mvn clean compile` — compilation
2. `mvn test` — unit tests
3. `mvn verify` — integration tests (with Testcontainers)
4. `scripts/quality-check.sh` — code quality
5. Security scan — dependency check

---

## Risk Assessment

| Risk | Impact | Mitigation |
|------|--------|------------|
| Oracle Free resource limits (2 CPU, 2GB) | HIGH | Profile connection pool, use virtual threads |
| Preview features instability | MEDIUM | Avoid preview, use finalized APIs only |
| Migration complexity (Outbox/Inbox) | HIGH | Incremental, backward-compatible |
| Test infrastructure flakiness | MEDIUM | Testcontainers with fixed versions, retries |
| Spring Boot 4.x breaking changes | MEDIUM | Check migration guide, test incrementally |

---

## Success Criteria

1. **All 15 Acceptance Tests (AT-01..AT-15) pass** with real infrastructure
2. **Zero critical/high vulnerabilities** in dependency scan
3. **p95 < 500ms** for order creation under 10 concurrent requests
4. **Two-instance deployment** survives single-instance failure
5. **Complete audit trail** for all order state transitions
6. **Documentation** updated for all architectural decisions