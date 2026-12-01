# Observability & Proposed Target SLOs

This document covers distributed tracing, metrics, structured logging, health probes, and proposed reliability targets.

> **Important**: All numeric SLIs/SLOs listed in Section 4 are **proposed design targets** for production operations—not measured benchmarks of the Phase 1 foundation.

---

## 1. Telemetry Pillars & Stack

| Pillar | Instrumentation | Collector / Storage | Visualization / Query |
| --- | --- | --- | --- |
| **Metrics** | Micrometer + Spring Boot Actuator (`/actuator/prometheus`) | Prometheus (scrape) | Grafana dashboards |
| **Traces** | Micrometer Tracing + OpenTelemetry (`opentelemetry-bom`) | OpenTelemetry Collector / Tempo or Jaeger | Grafana Tempo / Jaeger |
| **Logs** | Logback structured JSON via `shared/common-observability` | Promtail / Fluent Bit -> Loki | Grafana Loki |
| **Health Probes** | Spring Boot Actuator (`/actuator/health/liveness`, `/actuator/health/readiness`) | Kubernetes kubelet / Docker healthcheck | Cluster status & alerting |

---

## 2. Correlation & Trace Propagation

1. **Ingress (`api-gateway`)**: Extracts or generates `X-Correlation-Id` (`CorrelationConstants.HEADER_CORRELATION_ID`) and propagates `X-Causation-Id` plus W3C `traceparent` / `tracestate` headers downstream.
2. **HTTP Services**: `shared/common-observability` registers `CorrelationIdFilter` and `MdcTaskDecorator` to bind `correlationId`, `causationId`, `traceId`, and `spanId` into SLF4J MDC / structured JSON logs (`logback-spring.xml`) and echoes `X-Correlation-Id` in HTTP response headers.
3. **Kafka Messaging**: `DomainEventEnvelope<T>` carries `correlationId` and `causationId` explicitly alongside Kafka trace headers, allowing traces to span synchronous HTTP checkout calls and asynchronous `shipping-service` / `notification-service` consumers.

---

## 3. Key Metrics to Track Per Service

- **HTTP Golden Signals**: Request rate, error rate (4xx vs. 5xx), and latency percentiles (`http_server_requests_seconds` p50/p95/p99).
- **Resilience4j**: Circuit breaker state (`CLOSED`/`OPEN`/`HALF_OPEN`), retry counts, and timeout rejections.
- **JVM & Runtime**: Heap/non-heap usage, GC pauses, virtual/platform thread pool saturation, HikariCP DB connection pool active/pending connections.
- **Messaging & Outbox**:
  - `outbox_events_pending_count` and `outbox_oldest_pending_age_seconds`
  - Kafka consumer lag per consumer group/partition
  - Dead Letter Queue (`*.dlq`) message count (pageable alert if > 0 for critical domains)
- **Business & Domain KPIs**:
  - Checkout conversion / saga completion vs. compensation rate
  - Inventory reservation conflict/expiration rate
  - Payment authorization failure rate by provider

---

## 4. Proposed Target SLIs & SLOs (Design Targets)

> **Status**: *Proposed operational targets* to guide capacity planning, Resilience4j timeouts, and alerting thresholds in Phases 2–6.

| Journey / Tier | Proposed SLI | Proposed SLO Target (30-day rolling) |
| --- | --- | --- |
| **Edge & Catalog/Search Reads** (`GET /api/v1/products`, `/search`) | Availability (non-5xx responses) | **99.9%** availability |
| **Search & Product Detail Latency** | Server-side response time | **p95 <= 250 ms**, **p99 <= 600 ms** |
| **Cart Mutations** (`cart-service`) | Availability & latency | **99.9%** availability; **p95 <= 200 ms** |
| **Checkout & Payment** (`POST /api/v1/orders`) | Successful non-5xx processing (excluding user card declines / out-of-stock 4xx) | **99.95%** availability; **p95 <= 1,500 ms** |
| **Outbox Event Publication** (`order-service`, `payment-service`) | Time from DB commit to Kafka publish | **p99 <= 5 seconds** |
| **Async Notification Delivery** (`notification-service`) | Time from `OrderConfirmed` to provider handoff | **p95 <= 30 seconds** |
| **Search Index Freshness** (`search-service`) | Time from `ProductUpdated` commit to Elasticsearch visibility | **p95 <= 10 seconds** |

---

## 5. Alerting Strategy (Proposed)

- **Burn-rate alerts** on 5xx error budget for `api-gateway`, `order-service`, and `payment-service`.
- **Outbox stall alert**: `outbox_oldest_pending_age_seconds > 60` triggers high-priority investigation.
- **DLQ alert**: Any message routed to `ecommerce.order.events.dlq` or `ecommerce.payment.events.dlq` triggers an operational alert for replay/inspection.
- **HikariCP exhaustion**: Pending DB connections > 0 sustained for > 30 seconds.
