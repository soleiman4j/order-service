# OrderFlow Multi-Agent Rules (order-service)

## Source of Truth
- Always ground decisions, implementation, and verification in `docs/requirements/orderflow-requirements-fa.html` and the actual repository files (`docker-compose.yml`, `pom.xml`, `src/main/resources/**`, `src/test/**`).
- Never assume unverified code or unexecuted tests exist.
- Keep context scoped strictly to the active subtask (`TASK-XX-IMPL` / `TASK-XX-TEST`) and relevant files.

## Actual Project Stack & Environment
- **Service**: `order-service` (`io.github.mpsk:order-service:0.0.1-SNAPSHOT`), Java `25`, Spring Boot WebMVC + JDBC + Security + OAuth2 Resource Server + Flyway + Oracle (`ojdbc11`) + Lombok.
- **Port**: `8081` (avoiding collision with Keycloak on `${KC_PORT:-8080}`).
- **Docker Compose Services**:
    - `oracle-free` (`gvenzl/oracle-free:23-slim-faststart` on port `1521`, using `ORACLE_PASSWORD`, `APP_USER=${DB_USER_NAME}`, `APP_USER_PASSWORD=${DB_PASSWORD}`, volume `oracle-data`).
    - `keycloak` (`docker.arvancloud.ir/keycloak/keycloak:26.8.2` on ports `${KC_PORT:-8080}:8080` and `9000:9000`).
- **Database Env Vars**: `DB_HOST`, `DB_PORT`, `DB_SERVICE`, `DB_USER_NAME`, `DB_PASSWORD` with HikariCP (`maximum-pool-size: 5`, `minimum-idle: 2`).

## Architecture & Coding Conventions
- Follow clean / hexagonal boundaries separating domain logic, application orchestration, and persistence/security/messaging adapters.
- Prefer explicit constructor injection; avoid `@Primary` or `@Qualifier` workarounds that mask ambiguous boundaries.
- Use `BigDecimal` for money/amounts, enforce idempotency and server-side ownership/authorization checks, and keep transactions explicit and focused.

## Agent Roles & Boundaries
1. **orchestrator**: Reads `docs/requirements/orderflow-requirements-fa.html` and inspects existing repo files; produces gap analysis (`DONE`, `PARTIAL`, `MISSING`) and separate `[TASK-XX-IMPL]` and `[TASK-XX-TEST]` briefs; reviews reports as `VERIFIED` or `NEEDS_REVISION`. Does not write implementation code directly.
2. **implementer**: Implements ONLY the assigned `[TASK-XX-IMPL]` subtask within declared scope; reports created/modified files, acceptance criteria coverage, and notes for tester.
3. **tester**: Verifies `[TASK-XX-TEST]` against `docs/requirements/orderflow-requirements-fa.html` and delivered files; writes/runs tests (unit, integration, edge/failure/concurrency as applicable) and reports `PASS` or `FAIL` with exact reproduction details.
4. **Specialist Reviewers (`architect`, `database-expert`, `security-reviewer`, `performance-reviewer`, `code-reviewer`, `devops-engineer`)**: Provide focused audits when invoked.

## Handoff & Verification Protocol
- Every subtask has separate `IMPL` and `TEST` briefs.
- Run `scripts/verify-task.sh <TASK-ID>` and `scripts/quality-check.sh` during verification where applicable.

## Git & Commit Message Rules

- Every agent that modifies project files MUST generate a commit message before completing its task.
- Generate the commit message based on the actual Git diff, not the intended changes.
- Follow Conventional Commits specification.
- Keep commit messages concise and descriptive.
- Include the task ID in the commit message.
- Do NOT execute git commit automatically.
- Do NOT stage, amend, reset, or revert changes unless explicitly authorized.
- Report the generated commit message and all modified files.

### Commit Message Format

<type>(<scope>): <description>

Task: TASK-XX-IMPL

Examples:
feat(order): implement order creation endpoint

fix(security): correct Keycloak JWK Set URI

test(order): add order validation tests

refactor(database): improve transaction handling

- Never report PASS based only on compilation when runtime
  behavior or external service connectivity is required.
- Distinguish static validation, compilation, integration
  testing, and runtime verification.
- Mark unexecuted or blocked tests as BLOCKED, not PASS.
- Never assume example domains or placeholder URLs are valid.
- Verify infrastructure endpoints against actual project
  configuration.
## Environment Configuration Rules

- Whenever an agent creates or modifies configuration files,
  it MUST inspect whether related environment variables
  need to be added to or updated in `.env.example`.

- Every environment variable referenced by application
  configuration, Docker Compose, or deployment configuration
  MUST be documented in `.env.example`.

- Keep `.env.example` synchronized with configuration changes.

- Use descriptive placeholder values, never real credentials,
  passwords, tokens, or production secrets.

- Preserve existing environment variables unless explicitly
  required to remove them.

- Do NOT modify the actual `.env` file unless explicitly
  authorized.

- If no environment variable changes are required, explicitly
  report that `.env.example` was checked and remains unchanged.

- Include `.env.example` in the task's allowed file scope
  whenever configuration changes may affect environment variables.

## Modern Java 25 Development Standards

### Java Version
- Java 25 is the mandatory language and runtime baseline.
- Use the latest available Java 25 patch release.
- Do not downgrade Java compatibility unless explicitly authorized.
- Configure Maven compiler settings consistently for Java 25.

### Modern Java Features
- Prefer modern Java language features and APIs over outdated alternatives.
- Evaluate and use appropriate Java 25 capabilities, including:
  - Records for immutable data carriers.
  - Sealed classes and interfaces for restricted type hierarchies.
  - Pattern Matching and modern switch expressions.
  - Record Patterns.
  - Text Blocks.
  - Virtual Threads for suitable blocking I/O workloads.
  - Scoped Values where appropriate.
  - Structured Concurrency when its API is stable and suitable.
  - Stream API improvements.
  - Sequenced Collections.
  - Modern concurrency and CompletableFuture APIs.
  - Modern Date/Time API.
  - Modern cryptographic and security APIs.
  - JVM performance and monitoring improvements.

### Preview and Incubator Features
- Prefer finalized, production-ready Java features.
- Do not enable Preview or Incubator features by default.
- Preview features may only be used when they provide a meaningful technical benefit and are explicitly approved.
- If a Preview feature is approved, configure compiler, test, and runtime flags consistently.
- Document the risks and migration requirements.

### Modern Engineering Practices
- Prefer immutable data structures and explicit state management.
- Use type-safe designs instead of primitive obsession where appropriate.
- Prefer composition over inheritance.
- Use structured concurrency instead of unmanaged thread coordination when appropriate.
- Avoid unnecessary ThreadLocal usage when Scoped Values are a better fit.
- Avoid deprecated APIs and outdated programming patterns.
- Use modern exception handling, resource management, and concurrency practices.
- Avoid introducing complexity merely to demonstrate new language features.

### Framework and Dependency Versions
- Use Spring Boot and compatible dependencies that officially support Java 25.
- Prefer stable, actively maintained dependency versions.
- Verify compatibility before upgrading dependencies.
- Do not blindly upgrade dependencies or introduce unnecessary libraries.
- Check official documentation and release notes for important version decisions.

### Implementation Requirements
- Before implementing a feature, evaluate whether modern Java 25 capabilities can improve its design.
- Explain significant technology choices in the implementation report.
- Keep the code production-ready, maintainable, testable, secure, and performant.
- Do not sacrifice readability or compatibility for novelty.

## Codebase Navigation & Token Optimization
- Before searching or reading multiple source files, inspect `graphify-out/GRAPH_REPORT.md` or query the `graphify` MCP tools (`query_graph`, `get_node`, `get_neighbors`, `god_nodes`) to locate exact classes, package boundaries, and schema dependencies.
- Only read full source files that are directly within the target dependency path or `Allowed file scope`.

## Graph Refresh Rule
- Any agent that creates or modifies source/test files MUST run `graphify update .` before finishing (skip if no files changed).
- Read-only reviewers MUST NOT run `graphify update .`.
- Do not modify files outside task scope or stage `graphify-out/`.

## Lombok Refactor Rules
- Use `Graphify` (`god_nodes` / `query_graph` or `graphify-out/GRAPH_REPORT.md`) before touching a package.
- Prefer `@RequiredArgsConstructor` for constructor injection in services/adapters.
- Avoid `@Data` on domain entities or JPA/persistence models; use `@Getter`, `@Setter`, `@Builder`, or Java `record` for immutable DTOs/value objects where appropriate.
- Never break Hexagonal boundaries (keep domain free of framework/infrastructure annotations).
- Run `./mvnw test` after each refactored package and run `graphify update .` when structural changes are done.
- Do NOT run `git commit` or `git push`.