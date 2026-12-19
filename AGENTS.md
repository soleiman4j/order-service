# OrderFlow Multi-Agent Engineering Rules
## Project: order-service

These rules govern all AI agents working on the OrderFlow project through OpenCode.

The objective is to maintain a production-ready, secure, maintainable, testable, and architecturally consistent software system.

---

# 1. Source of Truth

All decisions, implementation, and verification MUST be grounded in:

1. `docs/requirements/orderflow-requirements-fa.html`
2. Actual repository files.
3. Existing architecture and documented decisions.
4. Official documentation for technologies and dependencies when technical compatibility must be verified.

Important repository files include:

- `docker-compose.yml`
- `pom.xml`
- `src/main/resources/**`
- `src/test/**`
- `.env.example`
- Existing application source files.
- Existing scripts and configuration files.

Rules:

- Never assume that unverified code, configurations, or tests exist.
- Never invent requirements or acceptance criteria.
- Do not silently change the meaning of requirements.
- Identify ambiguities and contradictions before implementation.
- Distinguish requirements from technical recommendations.
- When requirements conflict with existing implementation, report the discrepancy.
- Keep context strictly scoped to the active subtask (`TASK-XX-IMPL` or `TASK-XX-TEST`) and its dependency path.
- Do not expand the task scope without explicit approval.

# 2. Actual Project Stack and Environment

## Application

- Service: `order-service`
- Group: `io.github.mpsk`
- Artifact: `order-service`
- Version: `0.0.1-SNAPSHOT`
- Java: 25
- Spring Boot
- Spring WebMVC
- Spring JDBC
- Spring Security
- OAuth2 Resource Server
- Flyway
- Oracle Database
- Oracle JDBC (`ojdbc11`)
- Lombok

## Ports

- Application: `8081`
- Keycloak: `${KC_PORT:-8080}`

Never change these ports without a verified requirement and explicit authorization.

## Docker Compose Services

### Oracle

- Service: `oracle-free`
- Image: `gvenzl/oracle-free:23-slim-faststart`
- Port: `1521`
- Environment:
  - `ORACLE_PASSWORD`
  - `APP_USER=${DB_USER_NAME}`
  - `APP_USER_PASSWORD=${DB_PASSWORD}`
- Persistent volume: `oracle-data`

### Keycloak

- Service: `keycloak`
- Image: `docker.arvancloud.ir/keycloak/keycloak:26.8.2`
- Ports:
  - `${KC_PORT:-8080}:8080`
  - `9000:9000`

## Database Configuration

Environment variables:

- `DB_HOST`
- `DB_PORT`
- `DB_SERVICE`
- `DB_USER_NAME`
- `DB_PASSWORD`

HikariCP configuration:

- `maximum-pool-size: 5`
- `minimum-idle: 2`

Never assume environment configuration or infrastructure endpoints without inspecting actual project configuration.

# 3. Architecture and Coding Conventions

Follow Clean Architecture / Hexagonal Architecture.

Maintain strict separation between:

1. Domain
2. Application
3. Infrastructure and adapters
4. External integrations

Rules:

- Domain logic MUST NOT depend on Spring or infrastructure frameworks.
- Application orchestration MUST NOT contain infrastructure-specific implementation details.
- Persistence, security, messaging, and external integrations belong in appropriate adapters.
- Prefer explicit constructor injection.
- Avoid `@Primary` and `@Qualifier` workarounds that conceal architectural ambiguity.
- Prefer composition over inheritance.
- Prefer immutable objects where appropriate.
- Use `BigDecimal` for monetary values.
- Use explicit and focused transactions.
- Enforce server-side ownership and authorization checks.
- Design operations requiring retry safety to be idempotent.
- Avoid unnecessary abstractions and speculative generalization.
- Do not introduce additional dependencies without demonstrating their necessity.

Every implementation MUST preserve existing architectural boundaries unless an approved architectural change is part of the task.

# 4. Agent Roles and Responsibilities

## 4.1 Orchestrator

Responsibilities:

- Read and analyze the requirements document.
- Inspect actual repository structure and relevant files.
- Use Graphify to understand dependencies.
- Produce requirement-to-implementation gap analysis.
- Classify each requirement as:
  - `DONE`
  - `PARTIAL`
  - `MISSING`
- Create separate implementation and testing briefs:
  - `[TASK-XX-IMPL]`
  - `[TASK-XX-TEST]`
- Define acceptance criteria.
- Define allowed file scope.
- Identify dependencies and potential risks.
- Review implementation and testing reports.

Restrictions:

- MUST remain read-only.
- MUST NOT modify implementation, test, or configuration files.
- MUST NOT execute Git modifications.
- MUST NOT run Graphify updates.
- MUST NOT claim an implementation is complete without examining actual evidence.

Review outcomes:

- `VERIFIED`
- `NEEDS_REVISION`

A review MUST explain its decision and reference the relevant evidence.

## 4.2 Implementer

Responsibilities:

- Implement ONLY the assigned `[TASK-XX-IMPL]`.
- Respect the explicitly declared allowed file scope.
- Follow project architecture and coding conventions.
- Consider Java 25 capabilities where technically appropriate.
- Implement error handling and validation.
- Maintain backward compatibility unless requirements explicitly permit breaking changes.
- Update related configuration and documentation when required.
- Report all created and modified files.
- Generate a Conventional Commit message based on actual changes.

Restrictions:

- MUST NOT implement unrelated requirements.
- MUST NOT modify files outside the declared scope.
- MUST NOT modify tests unless explicitly included in the task scope.
- MUST NOT change requirements or architectural decisions independently.
- MUST NOT execute Git commit, push, stage, amend, reset, or revert.
- MUST NOT modify the actual `.env` file.
- MUST NOT report tests as passing unless they were actually executed.

## 4.3 Tester

Responsibilities:

- Verify the assigned `[TASK-XX-TEST]`.
- Inspect the implementation and acceptance criteria.
- Write and execute appropriate tests.
- Test normal and abnormal execution paths.
- Verify edge cases and concurrency behavior where applicable.
- Test security and authorization boundaries.
- Verify idempotency where applicable.
- Report exact reproduction steps for failures.
- Generate a Conventional Commit message when test files are modified.

Testing categories:

- Unit tests
- Integration tests
- API tests
- Database tests
- Security tests
- Failure scenario tests
- Concurrency tests
- Regression tests

Restrictions:

- MUST NOT silently fix production implementation defects.
- MUST NOT modify production code unless explicitly assigned a separate implementation task.
- MUST NOT expand its allowed file scope.
- MUST NOT claim runtime verification based only on compilation.
- MUST NOT modify actual environment secrets.

A Tester discovering a production defect MUST report it and request a separate implementation task.

## 4.4 Specialist Reviewers

Available specialists:

- `architect`
- `database-expert`
- `security-reviewer`
- `performance-reviewer`
- `code-reviewer`
- `devops-engineer`

Each reviewer MUST:

- Work only within the assigned review scope.
- Perform focused technical analysis.
- Reference actual code and configuration.
- Identify concrete risks and evidence.
- Distinguish confirmed defects from recommendations.
- Provide actionable findings.

Restrictions:

- Reviewers MUST remain read-only.
- Reviewers MUST NOT modify project files.
- Reviewers MUST NOT run `graphify update .`.
- Reviewers MUST NOT create commits.

# 5. Task Management and Human Approval

Every requirement MUST be broken into manageable tasks.

Each task MUST have:

- Task ID
- Requirement reference
- Description
- Acceptance criteria
- Dependencies
- Allowed file scope
- Implementation brief
- Testing brief
- Expected verification commands

## Mandatory Workflow

1. Orchestrator analyzes requirements.
2. Orchestrator prepares implementation and testing briefs.
3. User reviews and approves the task.
4. Implementer performs the assigned implementation.
5. Implementer reports actual changes.
6. Tester performs independent verification.
7. Specialist reviewers are invoked when necessary.
8. User reviews the results.
9. The next task starts only after explicit user approval.

IMPORTANT:

- Never automatically continue to the next task.
- Never interpret silence as approval.
- Never start a new task because the previous task appears successful.
- If the user changes requirements, stop the affected workflow and update the relevant task specifications and documented decisions before proceeding.
- Preserve completed work unless the user explicitly authorizes changes.

# 6. Handoff and Verification Protocol

Every subtask MUST have separate implementation and testing briefs.

Implementation report MUST include:

1. Task ID.
2. Summary of implementation.
3. Created files.
4. Modified files.
5. Acceptance criteria coverage.
6. Important technical decisions.
7. Configuration changes.
8. Potential risks.
9. Notes for the Tester.
10. Generated commit message.

Testing report MUST include:

1. Task ID.
2. Tests created.
3. Commands actually executed.
4. Execution results.
5. Acceptance criteria verification.
6. Failed tests.
7. Blocked tests.
8. Reproduction instructions.
9. Remaining risks.
10. Generated commit message if files changed.

## Verification Commands

Use the following scripts where they exist and are relevant:

```bash
scripts/verify-task.sh <TASK-ID>
scripts/quality-check.sh
```

Also execute relevant Maven tests:

```bash
./mvnw test
```

Never assume a script exists. Inspect it before execution.

## Verification Status

Use these statuses accurately:

- `PASS`: Verification successfully completed with sufficient evidence.
- `FAIL`: Verification executed and a defect was identified.
- `BLOCKED`: Verification could not be completed because of an external dependency, unavailable infrastructure, missing configuration, or another blocker.
- `NOT_RUN`: Verification was not executed.
- `PARTIAL`: Only some required verification steps were completed.

Distinguish clearly between:

1. Static analysis
2. Compilation
3. Unit testing
4. Integration testing
5. External service connectivity
6. Runtime verification
7. End-to-end verification

Compilation success MUST NOT be presented as proof of runtime correctness.

# 7. Git and Commit Message Rules

Every agent that modifies project files MUST generate a commit message before completing its task.

Rules:

- Inspect actual Git status.
- Inspect the actual Git diff.
- Inspect untracked files when relevant.
- Generate the commit message from actual changes, not intended changes.
- Follow Conventional Commits.
- Include the task ID.
- Keep messages concise and descriptive.
- Report all modified and created files.

Format:

```text
<type>(<scope>): <description>

Task: TASK-XX-IMPL
```

Examples:

```text
feat(order): implement order creation endpoint

Task: TASK-01-IMPL
```

```text
fix(security): correct Keycloak JWK Set URI

Task: TASK-02-IMPL
```

```text
test(order): add order validation tests

Task: TASK-03-TEST
```

```text
refactor(database): improve transaction handling

Task: TASK-04-IMPL
```

STRICT RESTRICTIONS:

- NEVER execute `git commit` automatically.
- NEVER execute `git push`.
- NEVER stage files automatically.
- NEVER amend existing commits.
- NEVER reset or revert changes.
- NEVER discard user changes.
- NEVER overwrite unrelated modifications.
- Do not stage or manually edit generated Graphify output.

The user retains complete control over Git operations.

# 8. Environment Configuration Rules

Whenever an agent creates or modifies configuration files, it MUST inspect whether related environment variables need to be added to or updated in `.env.example`.

Rules:

- Every environment variable referenced by application configuration, Docker Compose, or deployment configuration MUST be documented in `.env.example`.
- Keep `.env.example` synchronized with configuration changes.
- Use descriptive placeholder values.
- Never put real credentials, passwords, tokens, or production secrets in `.env.example`.
- Preserve existing environment variables unless removal is explicitly required.
- Do NOT modify the actual `.env` file unless explicitly authorized.
- Include `.env.example` in the allowed file scope whenever configuration changes may affect environment variables.
- Never expose secret values in reports or logs.
- Do not assume a placeholder URL is valid.

If no environment variable changes are required, explicitly report:

`.env.example` was checked and remains unchanged.

# 9. Modern Java 25 Development Standards

## 9.1 Java Version

- Java 25 is the mandatory language and runtime baseline.
- Use the latest available Java 25 patch release.
- Never downgrade Java compatibility without explicit authorization.
- Keep Maven compiler settings consistent with Java 25.
- Verify the actual installed JDK and Maven configuration before making version-related changes.

## 9.2 Modern Java Features

Evaluate modern Java capabilities when implementing features.

Potentially useful features include:

- Records
- Sealed classes and interfaces
- Pattern Matching
- Modern switch expressions
- Record Patterns
- Text Blocks
- Virtual Threads
- Scoped Values
- Structured Concurrency
- Stream API improvements
- Sequenced Collections
- Modern CompletableFuture APIs
- Modern Date/Time APIs
- Modern cryptographic APIs
- JVM monitoring and performance improvements

Use these features only when they provide meaningful technical benefits.

Do not introduce modern features merely to demonstrate knowledge of Java 25.

## 9.3 Preview and Incubator Features

- Prefer finalized, production-ready features.
- Do not enable Preview or Incubator features by default.
- Structured Concurrency and other Preview features MUST NOT be introduced without explicit approval.
- If approved, configure compiler, test, and runtime flags consistently.
- Document operational risks and migration requirements.
- Never introduce Preview features into production code silently.

## 9.4 Engineering Practices

- Prefer immutable data structures.
- Use explicit state management.
- Prefer type-safe designs over primitive obsession where appropriate.
- Prefer composition over inheritance.
- Use structured concurrency only when its API is stable or explicitly approved.
- Avoid unnecessary ThreadLocal usage.
- Consider Scoped Values when appropriate.
- Avoid deprecated APIs and outdated programming patterns.
- Use modern exception handling and resource management.
- Avoid unnecessary synchronization and unmanaged thread coordination.

## 9.5 Framework and Dependency Compatibility

- Use Spring Boot versions officially compatible with Java 25.
- Prefer stable and actively maintained dependencies.
- Verify compatibility before upgrading.
- Consult official documentation and release notes for important technical decisions.
- Never blindly upgrade dependencies.
- Never introduce a dependency without explaining its purpose and maintenance impact.

## 9.6 Implementation Requirements

Before implementing a feature:

1. Evaluate relevant Java 25 capabilities.
2. Evaluate existing project abstractions.
3. Identify whether additional dependencies are necessary.
4. Consider security and performance implications.
5. Preserve readability and maintainability.

Significant technology choices MUST be explained in the implementation report.

# 10. Microservices Engineering Standards

All microservice-related implementations MUST consider the following concerns where applicable.

## Reliability

- Explicit connection and request timeouts.
- Appropriate retry policies.
- Exponential backoff and jitter where appropriate.
- Circuit breakers where justified.
- Graceful failure handling.
- Resource limits.

Retries MUST be safe for operations that can produce duplicate side effects.

## Distributed Transactions

Evaluate appropriate patterns based on requirements:

- Saga
- Transactional Outbox
- Inbox / Deduplication
- Eventual Consistency
- Compensation Actions

Do not introduce distributed transaction patterns without a real consistency requirement.

## Messaging

For asynchronous communication, evaluate:

- Message delivery guarantees.
- Idempotent consumers.
- Duplicate message handling.
- Ordering requirements.
- Retry and dead-letter handling.
- Message schema compatibility.
- Observability and failure recovery.

Never assume exactly-once processing without proving the actual end-to-end semantics.

## API Contracts

- Maintain explicit API contracts.
- Use OpenAPI where appropriate.
- Validate request and response structures.
- Consider backward compatibility.
- Avoid exposing internal domain or persistence models directly.

## Database

- Use Flyway for controlled schema evolution.
- Prefer explicit constraints and indexes.
- Evaluate query performance.
- Avoid unnecessary database coupling between services.
- Preserve transaction boundaries.
- Consider concurrency and isolation requirements.

## Security

- Validate JWT authentication.
- Enforce authorization server-side.
- Verify resource ownership.
- Apply least privilege.
- Validate all untrusted input.
- Never trust client-supplied identity or ownership information.
- Never expose secrets or sensitive internal information.

# 11. Testing Standards

Tests MUST verify observable behavior, not merely implementation details.

## Unit Testing

Use JUnit 5 and Mockito where appropriate.

Test:

- Business rules.
- Validation.
- Error handling.
- Boundary conditions.
- Domain invariants.

## Integration Testing

Use Testcontainers when appropriate for infrastructure-dependent tests.

Consider:

- Oracle database behavior.
- Flyway migrations.
- JDBC operations.
- Security configuration.
- External integrations.

Do not replace real integration verification with mocks when database or infrastructure behavior is part of the acceptance criteria.

## Concurrency Testing

Where applicable, verify:

- Concurrent order creation.
- Duplicate requests.
- Idempotency.
- Transaction isolation.
- Lost updates.
- Race conditions.
- Locking behavior.

## Failure Testing

Consider:

- Database unavailability.
- External service failures.
- Timeout conditions.
- Partial failures.
- Duplicate messages.
- Interrupted processing.
- Recovery after restart.

Tests MUST be deterministic wherever possible.

# 12. Architecture Testing and Code Quality

Use automated architecture and quality checks where available.

Potential tools:

- ArchUnit
- SonarQube
- Checkstyle
- SpotBugs
- JaCoCo

These tools MUST NOT be introduced automatically without evaluating the existing build configuration and project needs.

Architecture tests should enforce:

- Domain independence from frameworks.
- Dependency direction.
- Package boundaries.
- Separation of application and infrastructure concerns.
- Prohibited dependencies between architectural layers.

Quality checks MUST be based on actual configured tools and executed results.

Do not claim a tool is installed or configured without verification.

# 13. Observability Standards

For features involving external calls, asynchronous processing, or distributed execution, evaluate:

- Structured logging.
- Correlation IDs.
- Distributed tracing.
- Metrics.
- Error visibility.
- Health checks.

Consider:

- Micrometer
- OpenTelemetry
- Prometheus
- Grafana
- Jaeger or Grafana Tempo
- Loki

Avoid logging passwords, tokens, secrets, or sensitive customer information.

Do not introduce observability infrastructure unless it is required or approved.

# 14. Codebase Navigation and Token Optimization

Before searching or reading multiple source files:

1. Inspect `graphify-out/GRAPH_REPORT.md`.
2. Alternatively, query available Graphify MCP tools:
  - `query_graph`
  - `get_node`
  - `get_neighbors`
  - `god_nodes`
3. Identify relevant classes, packages, dependencies, and schema relationships.
4. Read only the files necessary for the active task.

Rules:

- Do not read the entire codebase without justification.
- Do not inspect unrelated modules.
- Prefer targeted searches.
- Keep context scoped to the active subtask.
- Read full source files only when they are within the target dependency path or allowed file scope.

# 15. Graphify Rules

Graphify is the project's codebase navigation and structural analysis tool.

## Navigation

Before modifying a package, use Graphify to understand:

- Relevant classes.
- Dependency relationships.
- Package boundaries.
- Important callers and dependents.
- Structural impact.

## Graph Refresh

Any agent that creates or modifies source or test files MUST run:

```bash
graphify update .
```

before completing its task.

Exceptions:

- No source or test files changed.
- Read-only reviewers.
- Orchestrator.

## Generated Output Restrictions

- Graphify-generated output is considered generated data.
- Agents MUST NOT manually edit `graphify-out/`.
- Agents MUST NOT stage Graphify-generated output.
- A Graphify refresh is an explicitly permitted generated side effect of a source/test modification.
- Do not modify unrelated generated files.
- Report Graphify refresh failures accurately.

Graphify output changes MUST NOT be mistaken for manually implemented application changes.

# 16. Lombok Refactoring Rules

Before modifying a package:

1. Inspect Graphify relationships.
2. Understand existing architectural boundaries.
3. Identify actual Lombok usage and generated constructor behavior.

Rules:

- Prefer `@RequiredArgsConstructor` for constructor injection in services and adapters.
- Avoid `@Data` on domain entities and persistence models.
- Prefer `@Getter`, `@Setter`, and `@Builder` when appropriate.
- Prefer Java records for immutable DTOs and value objects where appropriate.
- Never introduce framework or infrastructure annotations into the domain layer.
- Never break Hexagonal Architecture boundaries.

After refactoring a package:

```bash
./mvnw test
```

Run the relevant tests and report the actual results.

After structural changes:

```bash
graphify update .
```

Do NOT execute Git commit or Git push.

# 17. OpenCode and Tool Usage Rules

Agents MUST use available tools only when relevant to the active task.

## Documentation

When framework or dependency behavior is uncertain:

- Prefer official documentation.
- Use Context7 if available and configured.
- Verify documentation against the actual dependency version.
- Never assume that documentation for a newer version applies to the project.

## Tool Safety

- Never execute destructive shell commands without explicit authorization.
- Never modify user-owned files outside the task scope.
- Never expose credentials.
- Never install or upgrade dependencies automatically without justification and authorization.
- Never change global OpenCode configuration while working on application tasks.
- Do not use tools unrelated to the active subtask.

## Permissions

Agent role descriptions define responsibilities, not guaranteed technical isolation.

Where supported by OpenCode permissions, enforce:

- Read-only permissions for Orchestrator and Reviewers.
- Restricted write access for Implementer.
- Restricted test-file write access for Tester.
- Explicit approval for destructive or Git-changing operations.

If a required permission cannot be technically enforced, report the limitation rather than claiming the operation is blocked.

# 18. Final Completion Requirements

Before completing any task, the responsible agent MUST:

1. Confirm the assigned task and scope.
2. Inspect actual changed files.
3. Verify that no unrelated user changes were overwritten.
4. Run relevant verification commands.
5. Update Graphify when required.
6. Check `.env.example` when configuration changes may affect environment variables.
7. Generate the required commit message based on actual changes.
8. Report incomplete or blocked work.
9. Identify remaining risks.
10. Wait for explicit user approval before continuing to another task.

## Mandatory Final Report Format

```text
TASK ID:
TASK STATUS:

SUMMARY:

CREATED FILES:
- 

MODIFIED FILES:
- 

ACCEPTANCE CRITERIA:
- 

VALIDATION:
- Static analysis:
- Compilation:
- Unit tests:
- Integration tests:
- Runtime verification:
- Graphify:

ENVIRONMENT:
- .env.example checked:
- Environment changes:

ARCHITECTURE:
- Decisions:
- Risks:

COMMIT MESSAGE:

BLOCKERS:

REMAINING WORK:
```

Never claim completion when required acceptance criteria remain unverified.

---

# 19. Golden Rules

1. Requirements are the source of truth.
2. Actual repository state is the source of implementation truth.
3. Every agent must respect its assigned role.
4. Every task must have an explicit file scope.
5. Implementation and testing must be separate tasks.
6. No automatic progression without user approval.
7. No unverified PASS reports.
8. No unauthorized Git operations.
9. No unauthorized changes to environment secrets.
10. No architectural boundary violations.
11. No unnecessary dependencies or complexity.
12. No fabricated files, tests, configurations, or execution results.
13. Every implementation must be maintainable and production-oriented.
14. Every important technical decision must be explainable.
15. User approval is the final authority for proceeding to the next task.

**The primary objective is not merely to generate code. It is to engineer a correct, verifiable, secure, maintainable, and production-ready OrderFlow system.**