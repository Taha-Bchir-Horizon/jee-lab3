# Campus Library REST API v3 (Jakarta EE 11 Web Profile — Lab 3)

Upgraded Jakarta EE 11 Web Profile implementation with JPA persistence (H2 `ExampleDS`), declarative JTA transactions, optimistic locking (`@Version`), Jakarta Concurrency async event handling, and Jakarta Security (HTTP Basic + role-based & programmatic authorization).

## Features
- **Persistence (JPA 3.2):** `BookEntity` (with `@Version`), `MemberEntity`, `LoanEntity`, and `EntityManager` repositories (`JOIN FETCH` queries)
- **Transactions & Concurrency:** `@Transactional` services + `OptimisticLockMapper` / `TransactionalConflictMapper` returning `409 Conflict` (`application/problem+json`)
- **Async Observer:** `@Observes(during = TransactionPhase.AFTER_SUCCESS) LoanCreated` dispatched via `ManagedExecutorService` (`java:app/concurrent/virtual`)
- **Jakarta Security:** `SecurityConfig` (`librarian`/`change-me` as `STAFF`, `student`/`change-me` as `MEMBER`), `web.xml` constraints, and programmatic loan ownership check

## Build & Run Tests
1. Package WAR (`target/campus-library-v3.war`) and deploy to WildFly 41:
   ```powershell
   mvn -DskipTests clean package
   ```
2. Run contract, security, and parallel optimistic-locking tests:
   ```powershell
   mvn test "-Dapi.base=http://localhost:8080/library-v3"
   ```
