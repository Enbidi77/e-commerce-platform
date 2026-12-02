# Local Development Guide

This guide explains how to start local infrastructure (Docker Compose + Keycloak + PostgreSQL + Kafka + Redis), obtain development JWT tokens, run individual or all microservices, and execute tests.

---

## 1. Prerequisites

1. **Java 21 LTS**: Set `JAVA_HOME` to JDK 21 (e.g., `C:\Users\PC\.jdks\ms-21.0.12` on Windows).
2. **Docker Desktop / Docker Engine + Compose v2**: Required for `infrastructure/compose/docker-compose.yml` and Testcontainers.
3. **PowerShell** (Windows) or **Bash/Zsh** (Linux/macOS). No global `mvn` installation is needed—use the bundled Maven Wrapper (`mvnw.cmd` / `./mvnw`).

---

## 2. Environment Configuration

Copy the environment template before starting Docker Compose or local services:

```powershell
cd D:\data\Doc\.content\e-com\backend
Copy-Item .env.example .env
```

Review `.env` if any host ports conflict with existing local services. **Never commit `.env` or production secrets.**

---

## 3. Starting Local Infrastructure (Docker Compose)

The Compose definition lives at [docker-compose.yml](file:///d:/data/Doc/.content/e-com/backend/infrastructure/compose/docker-compose.yml) on network `ecommerce-net`. Core services start by default so you do not need to launch Elasticsearch, MinIO, or Grafana when working on a single core service.

### 3.1 Compose Profiles & Services

| Profile Flag | Services Started | Host Ports | Purpose |
| --- | --- | --- | --- |
| *(default, no profile)* | `postgres` (`postgres:17-alpine`), `redis` (`redis:7-alpine`), `kafka` (`apache/kafka:3.9.0` KRaft), `kafka-init`, `keycloak` (`quay.io/keycloak/keycloak:26.1`) | Postgres `5432`, Redis `6379`, Kafka `9092`, Keycloak `8088` | Core databases (`customer_db`..`admin_db`, `keycloak_db`), cache, 27 Kafka topics (`EventTopics` + `.retry` + `.dlq`), OIDC realm `ecommerce` |
| `--profile search` | `elasticsearch` (`8.17.3`, single-node) | `9200` | Product search projection (`search-service`) |
| `--profile storage` | `minio` + `minio-init` (creates `product-media` bucket) | `9000` (API), `9001` (Console) | Object storage (`catalog-service`) |
| `--profile observability` | `otel-collector`, `prometheus`, `loki`, `grafana` | OTLP `4317`/`4318`, Prometheus `9090`, Loki `3100`, Grafana `3001` | Tracing, metrics, and log aggregation |
| `--profile all` | All of the above | All ports above | Full platform stack |

### 3.2 Common Compose Commands

```powershell
cd D:\data\Doc\.content\e-com\backend

# Validate Compose configuration
docker compose -f infrastructure/compose/docker-compose.yml config --quiet

# Start core infrastructure only (Postgres, Redis, Kafka + topics, Keycloak)
docker compose -f infrastructure/compose/docker-compose.yml up -d --wait

# Start core + search + storage
docker compose -f infrastructure/compose/docker-compose.yml --profile search --profile storage up -d --wait

# Start everything (core + search + storage + observability)
docker compose -f infrastructure/compose/docker-compose.yml --profile all up -d --wait

# Stop containers (keep volumes)
docker compose -f infrastructure/compose/docker-compose.yml --profile all down
```

---

## 4. Database Initialization & Flyway Migrations

On first startup, PostgreSQL runs [01-create-databases.sql](file:///d:/data/Doc/.content/e-com/backend/infrastructure/database/init/01-create-databases.sql) to create 12 isolated databases:
`customer_db`, `catalog_db`, `inventory_db`, `pricing_db`, `promotion_db`, `order_db`, `payment_db`, `shipping_db`, `notification_db`, `review_db`, `admin_db`, and `keycloak_db`.

Use [migrate-all.ps1](file:///d:/data/Doc/.content/e-com/backend/infrastructure/scripts/migrate-all.ps1) (or `migrate-all.sh`) to verify all databases exist and inspect/run Flyway migrations:

```powershell
# Verify Postgres readiness, database existence, and Flyway migration files
.\infrastructure\scripts\migrate-all.ps1

# Optional: execute Flyway migrations via Docker across all 11 PostgreSQL services
.\infrastructure\scripts\migrate-all.ps1 -ApplyFlyway
```

> Each PostgreSQL-backed service also runs Flyway automatically on startup when launched with the `local` profile.

---

## 5. Keycloak Local Identities & Obtaining Dev JWT Tokens

Keycloak imports [ecommerce-realm.json](file:///d:/data/Doc/.content/e-com/backend/infrastructure/keycloak/ecommerce-realm.json) on startup (`http://localhost:8088/realms/ecommerce`).

### 5.1 Pre-Seeded Local Dev Users (Password: `DevPass123!`)

| Username | Subject (`sub`) | Realm Role | Intended Testing Scope |
| --- | --- | --- | --- |
| `customer1` | `11111111-1111-4111-8111-111111111101` | `CUSTOMER` | Primary shopper profile, cart, checkout, order ownership |
| `customer2` | `11111111-1111-4111-8111-111111111102` | `CUSTOMER` | Secondary shopper for cross-customer `403` ownership isolation tests |
| `seller1` | `22222222-2222-4222-8222-222222222201` | `SELLER` | Catalog product/SKU management |
| `support1` | `33333333-3333-4333-8333-333333333301` | `SUPPORT` | Read-only support/admin inspection |
| `admin1` | `44444444-4444-4444-8444-444444444401` | `ADMIN` | Full `/api/v1/admin/**` backoffice actions |

### 5.2 Fetching Tokens via Helper Scripts

Use [get-dev-token.ps1](file:///d:/data/Doc/.content/e-com/backend/infrastructure/scripts/get-dev-token.ps1) (or `get-dev-token.sh`):

```powershell
# Get an access token for customer1
$CUST_TOKEN = .\infrastructure\scripts\get-dev-token.ps1 -Username customer1

# Get an admin token and print decoded JWT claims
$ADMIN_TOKEN = .\infrastructure\scripts\get-dev-token.ps1 -Username admin1 -ShowClaims

# Get a service-to-service client_credentials token (ecommerce-service-client)
$SVC_TOKEN = .\infrastructure\scripts\get-dev-token.ps1 -ServiceAccount

# Call a protected endpoint via api-gateway
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/customers/me" -Headers @{ Authorization = "Bearer $CUST_TOKEN" }
```

---

## 6. Building, Testing & Running Single Services

All modules build from `backend/` using the bundled Maven Wrapper (`3.3.4` / Maven `3.9.16`):

```powershell
$env:JAVA_HOME = "C:\Users\PC\.jdks\ms-21.0.12"

# Compile & run all unit, security, and ArchUnit tests across all 20 child modules (21 reactor projects)
.\mvnw.cmd spotless:check test

# Build and test a single service and its shared dependencies
.\mvnw.cmd -pl services/order-service -am test

# Run a single service locally against Docker Compose (IDE or CLI)
.\mvnw.cmd -pl services/api-gateway spring-boot:run "-Dspring-boot.run.profiles=local"
.\mvnw.cmd -pl services/customer-service spring-boot:run "-Dspring-boot.run.profiles=local"
```

### Profiles
- `local`: Connects to localhost backing services (`PostgreSQL`, `Redis`, `Kafka`, `Elasticsearch`, `MinIO`, `Keycloak`) with `DEBUG` logging for `com.ecommerce`, Swagger UI enabled, and `1.0` trace sampling.
- `test`: Standalone profile used by `.\mvnw.cmd test` (excludes external DataSource/JPA/Flyway auto-configuration where slice/unit tests run without Docker).

---

## 7. Service Port Map

Every service exposes a unique port in `src/main/resources/application.yml` (`8088` is reserved for Keycloak):

| Service | Port | Gateway Route Prefix | Primary Store |
| --- | --- | --- | --- |
| `api-gateway` | `8080` | Edge ingress | Stateless (Redis rate limiting) |
| `customer-service` | `8081` | `/api/v1/customers/**` | PostgreSQL (`customer_db`) |
| `catalog-service` | `8082` | `/api/v1/products/**`, `/api/v1/categories/**` | PostgreSQL (`catalog_db`) + MinIO |
| `inventory-service` | `8083` | `/api/v1/inventory/**` | PostgreSQL (`inventory_db`) |
| `cart-service` | `8084` | `/api/v1/carts/**` | Redis |
| `pricing-service` | `8085` | `/api/v1/pricing/**` | PostgreSQL (`pricing_db`) |
| `promotion-service` | `8086` | `/api/v1/promotions/**` | PostgreSQL (`promotion_db`) |
| `order-service` | `8087` | `/api/v1/orders/**` | PostgreSQL (`order_db`) |
| `payment-service` | `8089` | `/api/v1/payments/**`, `/api/v1/webhooks/payments/**` | PostgreSQL (`payment_db`) |
| `shipping-service` | `8090` | `/api/v1/shipments/**` | PostgreSQL (`shipping_db`) |
| `notification-service` | `8091` | Async event consumer (internal only) | PostgreSQL (`notification_db`) |
| `review-service` | `8092` | `/api/v1/reviews/**` | PostgreSQL (`review_db`) |
| `search-service` | `8093` | `/api/v1/search/**` | Elasticsearch |
| `admin-service` | `8094` | `/api/v1/admin/**` | PostgreSQL (`admin_db`) |

---

## 8. Useful Endpoints During Local Development

- **Health / Liveness / Readiness**: `http://localhost:<port>/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`
- **Prometheus Metrics**: `http://localhost:<port>/actuator/prometheus`
- **OpenAPI / Swagger UI** (`local` profile): `http://localhost:<port>/swagger-ui.html`
- **Keycloak OIDC Discovery**: `http://localhost:8088/realms/ecommerce/.well-known/openid-configuration`
- **Grafana** (`observability` profile): `http://localhost:3001`
- **MinIO Console** (`storage` profile): `http://localhost:9001`

---

## 9. Troubleshooting

- **`UnsupportedClassVersionError` or wrong JDK**: Verify `$env:JAVA_HOME` points to JDK 21 (`.\mvnw.cmd --version`).
- **Keycloak token fails / `Connection refused` on `8088`**: Run `docker compose -f infrastructure/compose/docker-compose.yml ps` and wait for `ecommerce-keycloak` to report `healthy` (~30s on cold start).
- **Missing Postgres databases after volume reuse**: Postgres `/docker-entrypoint-initdb.d` runs only on an empty volume. Run `.\infrastructure\scripts\migrate-all.ps1` to idempotently create any missing databases.
- **Kafka topic missing**: Verify `ecommerce-kafka-init` exited `0`, or inspect topics with `docker exec ecommerce-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list`.
- **Spotless formatting failure**: Run `.\mvnw.cmd spotless:apply` to fix line endings (`LF` on Java files) or unused imports.
- **ArchUnit failures**: Check `backend/integration-tests/architecture-tests` output for cross-service imports, field injection (`@Autowired`), `@CrossOrigin("*")`, or `Float`/`Double` monetary types.
