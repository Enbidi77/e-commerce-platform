# Local Development Guide

This guide explains how to build, test, and run the E-Commerce Microservices Platform locally.

---

## 1. Prerequisites

1. **Java 21 LTS**: Ensure `JAVA_HOME` points to a JDK 21 installation (e.g., `C:\Users\PC\.jdks\ms-21.0.12` on Windows).
2. **Docker Desktop / Docker Engine**: Required for Testcontainers and running local backing services (PostgreSQL, Redis, Kafka, Elasticsearch, MinIO, Keycloak).
3. **Git** and **PowerShell** (Windows) or **Bash/Zsh** (Linux/macOS).

---

## 2. Environment Configuration

Copy the environment template before starting local services:

```powershell
cd D:\data\Doc\.content\e-com\backend
Copy-Item .env.example .env
```

Review `.env` and adjust local ports/credentials only if they conflict with existing processes on your machine. **Never commit `.env` or production secrets.**

---

## 3. Building & Testing with Maven Wrapper

All modules build from `backend/` using the bundled Maven Wrapper (`3.3.4` / Maven `3.9.16`):

```powershell
$env:JAVA_HOME = "C:\Users\PC\.jdks\ms-21.0.12"

# Compile & run all unit + ArchUnit tests across all 19 child modules (20 reactor projects)
.\mvnw.cmd test

# Build a single service and its shared dependencies
.\mvnw.cmd -pl services/order-service -am test

# Run Spotless formatting check / apply (if configured in pom.xml)
.\mvnw.cmd spotless:check
.\mvnw.cmd spotless:apply
```

---

## 4. Local Infrastructure Endpoints (`.env.example`)

| Component | Default Local Endpoint | Notes |
| --- | --- | --- |
| **Keycloak (OIDC)** | `http://localhost:8088/realms/ecommerce` | JWKS: `/protocol/openid-connect/certs` |
| **PostgreSQL** | `localhost:5432` | User: `ecommerce_local`, per-service logical DBs |
| **Redis** | `localhost:6379` | Cart & hot caches |
| **Apache Kafka** | `localhost:9092` | Domain event topics + `.dlq` queues |
| **Elasticsearch** | `http://localhost:9200` | Product search projection |
| **MinIO** | `http://localhost:9000` | S3-compatible object storage |
| **OTLP Collector** | `http://localhost:4318` | OpenTelemetry HTTP ingestion |
| **MailHog / SMTP** | `localhost:1025` | Local notification testing |

---

## 5. Service Port Allocation & Profiles

Spring profiles:
- `local`: Connects to localhost backing services (`PostgreSQL`, `Redis`, `Kafka`, `Elasticsearch`, `MinIO`, `Keycloak`) with verbose local logging.
- `test`: Isolated test configuration used by JUnit 5 / MockMvc / Testcontainers suites.

### Service Port Map

Every service exposes a unique port in `src/main/resources/application.yml` (`8088` is reserved for Keycloak):

| Service | Port | Gateway Route Prefix | Primary Store |
| --- | --- | --- | --- |
| `api-gateway` | `8080` | Edge ingress | Stateless (Redis optional rate-limit) |
| `customer-service` | `8081` | `/api/v1/customers/**` | PostgreSQL (`customer_db`) |
| `catalog-service` | `8082` | `/api/v1/products/**`, `/api/v1/categories/**` | PostgreSQL (`catalog_db`) + MinIO |
| `inventory-service` | `8083` | `/api/v1/inventory/**` | PostgreSQL (`inventory_db`) |
| `cart-service` | `8084` | `/api/v1/carts/**` | Redis |
| `pricing-service` | `8085` | `/api/v1/pricing/**` | PostgreSQL (`pricing_db`) |
| `promotion-service` | `8086` | `/api/v1/promotions/**` | PostgreSQL (`promotion_db`) |
| `order-service` | `8087` | `/api/v1/orders/**` | PostgreSQL (`order_db`) |
| `payment-service` | `8089` | `/api/v1/payments/**` | PostgreSQL (`payment_db`) |
| `shipping-service` | `8090` | `/api/v1/shipments/**` | PostgreSQL (`shipping_db`) |
| `notification-service` | `8091` | Async event consumer | PostgreSQL (`notification_db`) |
| `review-service` | `8092` | `/api/v1/reviews/**` | PostgreSQL (`review_db`) |
| `search-service` | `8093` | `/api/v1/search/**` | Elasticsearch |
| `admin-service` | `8094` | `/api/v1/admin/**` | PostgreSQL (`admin_db`) |

---

## 6. Useful Endpoints During Local Development

Once a service is running locally:
- **Health**: `GET http://localhost:<port>/actuator/health`
- **Liveness**: `GET http://localhost:<port>/actuator/health/liveness`
- **Readiness**: `GET http://localhost:<port>/actuator/health/readiness`
- **Prometheus Metrics**: `GET http://localhost:<port>/actuator/prometheus`
- **OpenAPI / Swagger UI** (`local` profile): `http://localhost:<port>/swagger-ui.html`

---

## 7. Troubleshooting

- **`UnsupportedClassVersionError` or wrong JDK**: Verify `$env:JAVA_HOME` is set to JDK 21 and run `.\mvnw.cmd -version` to confirm `Java version: 21.x`.
- **Docker / Testcontainers failures**: Confirm Docker Desktop is running before executing integration tests.
- **ArchUnit failures**: Check `backend/integration-tests/architecture-tests` test output for cross-service imports, field injection (`@Autowired`), or `Float`/`Double` monetary types.
