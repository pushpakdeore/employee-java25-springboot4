# Java 25 + Spring Boot 4 Migration Report

## Summary

The Employee Leave Management System has been migrated from **Java 8 + Spring Boot 2.7.18**
to **Java 25 + Spring Boot 4.1.0**. The migration covered the build configuration, the Gradle
toolchain/wrapper, the `javax.*` → `jakarta.*` namespace move, and the replacement of Java APIs
that are removed or deprecated-for-removal in modern JDKs. All public REST endpoints behave
identically to the pre-migration application (verified against the samples in `README.md`).

## Versions: Old → New

| Component | Old | New |
|---|---|---|
| Java (source/runtime) | 8 (`1.8`) | 25 (Temurin 25.0.3, LTS) |
| Spring Boot | 2.7.18 | 4.1.0 |
| Spring Framework | 5.3.x (transitive) | 7.x (transitive) |
| Hibernate ORM / Jakarta Persistence | 5.6 / `javax.persistence` | 7.x / `jakarta.persistence` 3.2 |
| Bean Validation | `javax.validation` | `jakarta.validation` |
| Common Annotations | `javax.annotation` | `jakarta.annotation` |
| JAXB | `javax.xml.bind` (jaxb-api 2.3.1 + jaxb-runtime 2.3.8) | `jakarta.xml.bind` (BOM-managed jakarta API + jaxb-runtime 4.x) |
| Gradle | 7.6.4 | 9.6.0 |
| `io.spring.dependency-management` plugin | 1.0.15.RELEASE | 1.1.7 |

### Why Spring Boot 4.1.0

`4.1.0` is the latest stable (GA) Spring Boot 4.x release available at migration time
(`4.0.7` and `4.1.0` were the newest stable lines; later entries were milestones/RCs). It is
fully compatible with the repo, so no older patch was needed.

## Dependency Changes (`build.gradle`)

- `org.springframework.boot` plugin `2.7.18` → `4.1.0`.
- `io.spring.dependency-management` plugin `1.0.15.RELEASE` → `1.1.7`.
- Replaced `sourceCompatibility`/`targetCompatibility = 1.8` and the per-task
  `JavaCompile` 1.8 settings with a Gradle Java **toolchain** pinned to language version 25.
- JAXB dependencies moved to Jakarta and are now BOM-managed (versions removed):
  - `javax.xml.bind:jaxb-api:2.3.1` → `jakarta.xml.bind:jakarta.xml.bind-api`
  - `org.glassfish.jaxb:jaxb-runtime:2.3.8` → `org.glassfish.jaxb:jaxb-runtime` (4.x via BOM)
- Gradle wrapper distribution updated to `gradle-9.6.0-bin.zip` (required to run on / target JDK 25
  and to support the Spring Boot 4.1 plugin).

## Major Code Migrations

### 1. `javax.*` → `jakarta.*` namespace migration

All Jakarta EE imports were moved (no behavioral change):

| Area | Files |
|---|---|
| `javax.persistence.*` → `jakarta.persistence.*` | `entity/Employee.java`, `entity/LeaveRequest.java` |
| `javax.validation.*` → `jakarta.validation.*` | `dto/EmployeeRequestDto.java`, `dto/LeaveRequestDto.java`, `controller/EmployeeController.java`, `controller/LeaveController.java` |
| `javax.annotation.*` → `jakarta.annotation.*` | `config/DataLoader.java`, `legacy/LegacyLeaveMonitor.java`, `legacy/LegacySecurityConfig.java` |
| `javax.xml.bind.*` → `jakarta.xml.bind.*` | `service/ReportService.java`, `dto/LegacyLeaveReportItemDto.java`, `dto/LegacyLeaveReportXmlDto.java` |

### 2. Removed / deprecated-for-removal JDK APIs

These were the only hard compile blockers and the main runtime-modernization targets:

- **`Thread.suspend()` / `Thread.resume()`** — *removed* in JDK 25 (hard compile error).
  `LegacyLeaveMonitor` was rewritten to use a cooperative pause/resume mechanism
  (`volatile` paused flag + `Object.wait()/notifyAll()` on a lock) and a cooperative stop
  (`AtomicBoolean running` + `Thread.interrupt()`), replacing `suspend()/resume()/stop()`.
  Public method names (`startMonitor`, `pauseMonitor`, `resumeMonitor`, `stopMonitor`,
  `shutdown`) are unchanged.
- **`Class.newInstance()`** — deprecated. `LegacyServiceFactory` now uses
  `getDeclaredConstructor().newInstance()` and catches `ReflectiveOperationException`.
- **`Object.finalize()`** — deprecated for removal. `LegacyResourceHolder` now implements
  `AutoCloseable` with `close()` (Spring invokes it on bean destruction), instead of overriding
  `finalize()`.
- **`SecurityManager` / `System.setSecurityManager()`** — permanently disabled in JDK 24+
  (JEP 486) and deprecated for removal. `LegacySecurityConfig` no longer references
  `SecurityManager`; if the (previously off-by-default) `legacy.security.manager.enabled`
  property is set, it now logs a warning that the SecurityManager is no longer available.
  Default behavior (no SecurityManager installed) is unchanged.

## Breaking / Behavior Changes

- **No observable API/behavior changes.** All nine endpoints produce output identical to the
  `README.md` samples (verified — see below).
- Internal-only changes: the legacy monitor thread is now stopped cooperatively rather than via
  `Thread.stop()`; `LegacyResourceHolder` cleanup happens via `AutoCloseable.close()` on Spring
  shutdown rather than via `finalize()`. Neither is reachable through a public endpoint.

## Build / Test / Run Results

- `./gradlew clean build` → **BUILD SUCCESSFUL** (includes the `EmployeeApplicationTests.contextLoads` test).
- Application starts: `Started EmployeeApplication ... using Java 25.0.3`, banner `Spring Boot (v4.1.0)`, no errors.
- All endpoints verified via `curl` and match README samples:
  `POST/GET /employees`, `GET /employees/{id}`, `POST/GET /leaves`,
  `PUT /leaves/{id}/approve`, `PUT /leaves/{id}/reject`,
  `GET /reports/legacy-leaves`, `GET /reports/xml` (Jakarta JAXB), plus validation-failure handling.

### Commands used to verify

```bash
export JAVA_HOME=<path-to-jdk-25>
export PATH=$JAVA_HOME/bin:$PATH

./gradlew clean build          # compile + test
./gradlew bootRun              # start app on :8080

curl -s http://localhost:8080/employees
curl -s http://localhost:8080/employees/1
curl -s -X POST http://localhost:8080/employees -H 'Content-Type: application/json' \
  -d '{"name":"Priya Sharma","email":"priya.sharma@example.com","department":"Engineering","joiningDate":"2022-04-15"}'
curl -s -X POST http://localhost:8080/leaves -H 'Content-Type: application/json' \
  -d '{"employeeId":1,"leaveType":"SICK","fromDate":"2024-09-10","toDate":"2024-09-12","reason":"Medical rest"}'
curl -s http://localhost:8080/leaves
curl -s -X PUT http://localhost:8080/leaves/1/approve
curl -s -X PUT http://localhost:8080/leaves/2/reject
curl -s http://localhost:8080/reports/legacy-leaves
curl -s http://localhost:8080/reports/xml
```

## Remaining Risks / Follow-ups

These are **non-blocking** — the project builds, tests, and runs on Java 25 + Spring Boot 4.
They were intentionally left to preserve exact runtime behavior and keep the migration focused,
and are recommended as a follow-up code-quality modernization:

1. **`java.util.Date` + `@Temporal`** (`Employee`, `LeaveRequest`): `@Temporal`/`TemporalType`
   are now *deprecated* in Jakarta Persistence 3.2 (they only exist for `java.util.Date`/`Calendar`
   mappings). Migrating the entity/service date fields to `java.time` (`LocalDate`/`LocalDateTime`)
   would remove these deprecation warnings. Left as-is to avoid changing date parsing/serialization
   output (the `@JsonFormat` patterns and XML date formats currently match the README exactly).
2. **`java.util.Calendar` / `java.text.SimpleDateFormat`** (`LeaveRequestService`, `ReportService`,
   `EmployeeService`, `LegacyLeaveReportGenerator`): replace with `java.time` +
   `DateTimeFormatter` (immutable, thread-safe). Functional today, but `SimpleDateFormat` is mutable
   and not thread-safe.
3. **`Hashtable` / `Vector`** (`LegacyLeaveCache`): not deprecated and still functional; could be
   modernized to `ConcurrentHashMap` / `CopyOnWriteArrayList`. `getAuditTrailSnapshot()` currently
   returns `Vector<String>`; changing it would alter a (internal) method signature.

No `TODO`s were left in the source. All compile errors and namespace migrations are fully resolved.
