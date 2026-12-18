# Task Brief: MOD-01 through MOD-07 — Foundation & Code Quality

## Task IDs
- MOD-01-IMPL / MOD-01-TEST: Sealed Types for Domain Events
  - MOD-02-IMPL / MOD-02-TEST: Pattern Matching & Switch Expressions
  - MOD-03-IMPL / MOD-03-TEST: Text Blocks for SQL
  - MOD-04-IMPL / MOD-04-TEST: Records for Immutable Domain Models
  - MOD-05-IMPL / MOD-05-TEST: Sequenced Collections
  - MOD-06-IMPL / MOD-06-TEST: Exception Hierarchy Cleanup
  - MOD-07-IMPL / MOD-07-TEST: Validation Consolidation

## Scope
Modernize domain layer and application layer using Java 25 features:
- Convert enums to sealed interfaces where appropriate
  - Use pattern matching in status transitions
  - Convert SQL strings to text blocks
  - Convert Order and OrderItem from classes to records
  - Use SequencedCollection for ordered items
  - Clean up exception hierarchy
  - Consolidate validation (Bean Validation + domain)

## Files to Modify
- `src/main/java/io/github/mpsk/orderservice/domain/model/OrderStatus.java`
  - `src/main/java/io/github/mpsk/orderservice/domain/model/Order.java`
  - `src/main/java/io/github/mpsk/orderservice/domain/model/OrderItem.java`
  - `src/main/java/io/github/mpsk/orderservice/domain/exception/*.java`
  - `src/main/java/io/github/mpsk/orderservice/application/exception/*.java`
  - `src/main/java/io/github/mpsk/orderservice/infrastructure/adapter/out/persistence/jdbc/*.java` (SQL)
  - `src/main/java/io/github/mpsk/orderservice/application/service/order/CreateOrderService.java` (validation)
  - Test files as needed

## Requirements
1. **MOD-01**: Make `OrderStatus` a sealed interface with permitted subclasses for each status
   2. **MOD-02**: Use switch expressions and pattern matching in `Order.changeStatus()` and `RequestHashCalculator`
   3. **MOD-03**: Convert all SQL strings in JdbcTemplate to text blocks ("""...""")
   4. **MOD-04**: Convert `Order` and `OrderItem` to records (immutable, with validation in constructors)
   5. **MOD-05**: Use `SequencedCollection` / `List.copyOf()` for order items
   6. **MOD-06**: Unify exception hierarchy - DomainException as base, specific exceptions extend it
   7. **MOD-07**: Add Bean Validation annotations (@NotNull, @Positive, @Size) to DTOs/commands, keep domain validation

## Constraints
- Must maintain binary compatibility for external APIs (DTOs, commands, results)
  - All existing tests must pass
  - No Preview features without explicit approval
  - Preserve hexagonal architecture boundaries

## Acceptance Criteria
1. `mvn clean compile` succeeds
   2. `mvn test` - all 56 unit tests pass
   3. Domain models are immutable records
   4. Status transitions use pattern matching
   5. SQL uses text blocks
   6. Exception hierarchy is clean
   7. Validation annotations on DTOs/commands
   8. `.env.example` unchanged (no config changes)

## Testing Requirements
- Update tests for record constructors if needed
  - Verify validation still works (domain + Bean Validation)
  - Test status transitions with pattern matching
  - No new test infrastructure needed