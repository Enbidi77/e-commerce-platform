# Deployment Architecture

This document contrasts the **local development topology (Docker Compose)** with the **production target topology (Kubernetes / Helm)**, and defines health probes, container standards, and zero-downtime migration/event evolution practices.

---

## 1. Environment Topology Comparison

| Concern | Local Development (`Docker Compose`) | Production (`Kubernetes / Helm`) |
| --- | --- | --- |
| **Compute** | Local JVM processes (`mvnw spring-boot:run`) or Compose containers for all/selected services | Kubernetes `Deployment` per microservice with HorizontalPodAutoscaler (HPA) |
| **Ingress** | `api-gateway` exposed on localhost (`http://localhost:8080`) | Cloud LoadBalancer / Ingress Controller -> `api-gateway` -> internal ClusterIP Services |
| **Databases** | Shared PostgreSQL instance with per-service logical databases (`customer_db`, `catalog_db`, etc.) | Managed PostgreSQL (RDS/CloudSQL) with per-service isolated databases/credentials |
| **Cache & Cart** | Single-node Redis container | Managed Redis (cluster/HA with replication) |
| **Search** | Single-node Elasticsearch container (security disabled or basic local auth) | Multi-node Elasticsearch cluster with dedicated master/data nodes |
| **Messaging** | Single-broker Kafka (KRaft mode) | Multi-broker Kafka cluster (RF >= 3, `min.insync.replicas >= 2`) |
| **Identity** | Local Keycloak container with pre-imported realm (`ecommerce-local`) | Highly available Keycloak cluster backed by managed PostgreSQL |
| **Object Storage** | Local MinIO container | S3 / GCS or managed S3-compatible object storage |
| **Observability** | Local Prometheus, Grafana, Loki, OpenTelemetry Collector containers | Managed/cluster Prometheus, Grafana, Loki, Tempo/OTel Collector |

---

## 2. Container Image Standards

Every microservice provides a multi-stage `Dockerfile` in `backend/services/<service>/Dockerfile`:

1. **Build Stage**: Uses Maven Wrapper on `eclipse-temurin:21-jdk-jammy` to install the non-recursive root POM (`./mvnw -B -N install -DskipTests`) and required `shared/*` modules (`-f shared/<module>/pom.xml install -DskipTests`), then packages the target service (`./mvnw -B -f services/<service>/pom.xml package -DskipTests`) without requiring sibling service directories in the Docker build context.
2. **Runtime Stage**: Uses a minimal **Java 21 JRE** base image (`eclipse-temurin:21-jre-jammy`).
3. **Non-Root Execution**: Creates and switches to an unprivileged OS user/group (`appuser` / `appgroup`) before `ENTRYPOINT`.
4. **JVM Container Ergonomics**: Runs with container-aware memory flags (`-XX:+UseContainerSupport`, `-XX:MaxRAMPercentage=75.0`) and graceful shutdown enabled (`server.shutdown: graceful`).

---

## 3. Health Probes & Graceful Shutdown

Every service exposes Spring Boot Actuator probes (`management.endpoint.health.probes.enabled=true`):

| Probe | Endpoint | Purpose | Failure Behavior |
| --- | --- | --- | --- |
| **Startup Probe** | `/actuator/health/liveness` | Allows slow cold-start JVM initialization without premature restarts | Restarts pod only after startup threshold expires |
| **Liveness Probe** | `/actuator/health/liveness` | Detects broken JVM / deadlocked app state (excludes downstream DB/Kafka checks so a transient DB outage does not trigger a restart storm) | Kubernetes restarts container |
| **Readiness Probe** | `/actuator/health/readiness` | Checks `readinessState` plus required local dependencies (DB, Redis, Elasticsearch) | Removes pod from Service endpoints; stops routing traffic |

**Graceful Shutdown**:
- `server.shutdown: graceful` with `spring.lifecycle.timeout-per-shutdown-phase: 30s` gives in-flight HTTP requests and Kafka poll loops time to drain before `SIGTERM` exits the JVM.

---

## 4. Zero-Downtime Database & Event Evolution

Because rolling updates run version `N-1` and version `N` pods simultaneously:

### 4.1 Database Migrations (Expand & Contract)
1. **Expand**: Add new nullable columns, new tables, or new indexes in Flyway `V(N)`. Both old (`N-1`) and new (`N`) code run cleanly against the expanded schema.
2. **Migrate / Backfill**: Deploy version `N` application code that writes to both/new structures and backfills historical rows if needed.
3. **Contract**: Once `N-1` pods are completely drained, a subsequent Flyway migration drops deprecated columns or enforces `NOT NULL`.
- **Prohibited**: Never rename or drop an actively read column in a single release.

### 4.2 Backward-Compatible Event Evolution
- Consumers deserialize with unknown-field tolerance (`FAIL_ON_UNKNOWN_PROPERTIES = false`).
- New optional fields keep `eventVersion = 1`.
- Breaking payload restructuring increments `eventVersion` (e.g., `2`) and requires a dual-read consumer rollout before the producer switches or stops emitting `v1`.
