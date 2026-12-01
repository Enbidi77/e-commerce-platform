# ADR-001: Java 21 LTS, Spring Boot 4.1.3 & Spring Cloud 2025.1.5 Baseline

- **Status**: Accepted
- **Date**: 2026-12-01
- **Context**: Establishing a modern, mutually compatible, long-lived JVM and Spring ecosystem baseline for all 14 microservices, shared modules, and test suites.

## Decision

1. **Java Runtime**: **Java 21 LTS** (`<java.version>21</java.version>`).
   - Provides Virtual Threads (Project Loom), Records, Pattern Matching, and Sequenced Collections on a widely supported LTS baseline installed in the build environment (`ms-21.0.12`).
2. **Build Tooling**: **Maven Wrapper (`3.3.4`)** targeting **Apache Maven `3.9.16`** with a multi-module reactor (`com.ecommerce:ecommerce-platform:0.1.0-SNAPSHOT`), plus Spotless (`3.12.0`) for consistent formatting.
3. **Core Framework & Ecosystem BOMs** (pinned in `backend/pom.xml`):
   - **Spring Boot**: `4.1.3` (`spring-boot-starter-parent`, providing Spring Framework 7.0.x, Jakarta EE 11, Tomcat 11, Jackson 3 `3.1.8`, JUnit Jupiter `6.0.3`, Flyway `12.4.0`, Micrometer `1.17.3`, Micrometer Tracing `1.7.3`, Spring Kafka `4.1.3`).
   - **Spring Cloud**: `2025.1.5` (`spring-cloud-dependencies`, Oakwood release train compatible with Boot 4.1.x), using `spring-cloud-starter-gateway-server-webflux` + `spring-cloud-starter-circuitbreaker-reactor-resilience4j` for `api-gateway`.
   - **Resilience4j**: `2.4.0` (`resilience4j-bom` + `resilience4j-spring-boot4`).
   - **OpenTelemetry**: `1.62.0` (`opentelemetry-bom`, managed via `spring-boot-starter-opentelemetry`).
   - **Testcontainers**: `2.0.5` (`testcontainers-bom`, `spring-boot-testcontainers`).
   - **API Docs**: `springdoc-openapi` `3.1.1` (`webmvc-ui` for servlet services, `webflux-ui` for `api-gateway`).
   - **Mapping & Architecture Governance**: MapStruct `1.6.3`, ArchUnit `1.5.1` (`archunit-junit5`), and `logstash-logback-encoder` `9.0` (Jackson 3 compatible).

## Alternatives Considered

- **Spring Boot 3.5.x LTS**: Stable alternative, but Spring Boot `4.1.3` + Spring Cloud `2025.1.5` already have full GA ecosystem compatibility across Resilience4j `2.4.0`, Springdoc `3.1.1`, Jackson 3, and `logstash-logback-encoder` `9.0`, avoiding a near-term major Spring Boot 3 -> 4 migration.
- **Java 25**: Not yet installed in the local/CI toolchain; Java 21 LTS is universally supported across base JRE images and local JDKs.
- **Gradle**: Rejected in favor of Maven Wrapper for deterministic BOM inheritance and standardized enterprise build tooling.

## Consequences

### Positive
- Single centrally managed dependency graph in `backend/pom.xml` prevents version skew across 19 child modules (3 shared, 14 services, 2 test suites; 20 reactor projects including root POM).
- Boot 4.1.x brings Jackson 3 (`tools.jackson.databind.ObjectMapper`), Jakarta EE 11, JUnit 6, and first-class OpenTelemetry integration.

### Negative / Migration Notes for Developers
- Boot 4 starter renames apply across all POMs (`spring-boot-starter-webmvc`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-aspectj`, `spring-boot-starter-flyway`).
- JSON serialization code uses Jackson 3 (`tools.jackson.databind.ObjectMapper`) while Jackson annotations remain `com.fasterxml.jackson.annotation.*`.
