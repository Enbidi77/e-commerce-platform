# End-to-End Tests (`end-to-end-tests`)

Cross-service integration and checkout Saga verification module.

## Phase 1 Status

- Wired into the multi-module Maven reactor with `Testcontainers 2.0.5`, `spring-boot-starter-restclient`, `common-observability`, `common-messaging`, and `common-security-test`.
- `E2EPlatformContractTest` runs during `.\mvnw.cmd test` without requiring a running Docker daemon.

## Upcoming Phases (Phase 5/6)

- Full Testcontainers / Docker Compose orchestration tests (`*IT.java`) covering:
  - Gateway -> Keycloak JWT -> Cart -> Order -> Inventory -> Payment -> Shipping Saga flow
  - Outbox publishing, consumer idempotency, and compensation paths
  - Correlation ID and OpenTelemetry trace propagation across HTTP + Kafka
