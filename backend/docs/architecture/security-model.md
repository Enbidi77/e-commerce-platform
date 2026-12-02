# Security Model

This document defines authentication, authorization, the `shared/common-security` baseline, `api-gateway` edge enforcement, service-to-service trust, and external webhook verification for the E-Commerce Microservices Platform.

---

## 1. Identity & Authentication (Keycloak OAuth2 / OIDC)

- **Identity Provider**: **Keycloak (`quay.io/keycloak/keycloak:26.1`)** serves as the centralized OAuth2 / OpenID Connect (OIDC) Authorization Server on port `8088` in local dev.
- **Realm**: `ecommerce` ([ecommerce-realm.json](file:///d:/data/Doc/.content/e-com/backend/infrastructure/keycloak/ecommerce-realm.json))
  - **Issuer URI**: `${KEYCLOAK_ISSUER_URI:http://localhost:8088/realms/ecommerce}`
  - **JWK Set URI**: `${KEYCLOAK_JWK_SET_URI:http://localhost:8088/realms/ecommerce/protocol/openid-connect/certs}`
- **No `identity-integration` pass-through service**: User registration/login flows, token issuance, JWKS key rotation, and MFA live in Keycloak. `customer-service` stores business-level customer profiles and shipping addresses keyed by the immutable JWT `sub` claim.

### 1.1 Keycloak OAuth2 Clients

| Client ID | Type / Grant | Purpose |
| --- | --- | --- |
| `ecommerce-web` | Public (Authorization Code + PKCE `S256`) | Browser SPA / mobile storefront (`http://localhost:3000/*`) |
| `ecommerce-gateway` | Confidential | Edge gateway OAuth2 client integration |
| `ecommerce-service-client` | Confidential (`client_credentials`, audience `ecommerce-internal`) | Service-to-service `/internal/**` authentication |
| `ecommerce-dev-cli` | Public (Direct Access Grants enabled) | Local CLI / test token acquisition via `get-dev-token.{ps1,sh}` |

---

## 2. Role-Based Access Control (RBAC)

Realm roles defined in Keycloak (`realm_access.roles`) and `com.ecommerce.common.security.PlatformRole` are mapped to Spring Security authorities with the `ROLE_` prefix (`PlatformAuthorities`):

| Role | Spring Authority | Intended Persona & Capabilities |
| --- | --- | --- |
| `CUSTOMER` | `ROLE_CUSTOMER` | Manage own profile & addresses, manage own cart, place/view/cancel own orders, submit verified-purchase reviews |
| `SELLER` | `ROLE_SELLER` | Create/update own catalog products & SKUs, view inventory & fulfillment status for own SKUs |
| `SUPPORT` | `ROLE_SUPPORT` | Read-only lookup of customer orders, shipments, and payment statuses; bounded support operations via `admin-service` |
| `ADMIN` | `ROLE_ADMIN` | Full backoffice administration via `admin-service`, catalog moderation, system-wide overrides, refund approvals, audit review |

---

## 3. Shared Security Module (`shared/common-security`)

All 14 services depend on `com.ecommerce:common-security`, which auto-configures consistent JWT parsing and RFC 9457 security error responses without duplicating boilerplate across services:

### 3.1 Core Components (`com.ecommerce.common.security`)
- **`KeycloakJwtGrantedAuthoritiesConverter`**: Extracts:
  - `realm_access.roles` -> `ROLE_<UPPERCASE_ROLE>`
  - Optional `resource_access.<clientId>.roles` -> `ROLE_<UPPERCASE_ROLE>` (configured via `ecommerce.security.jwt.client-id`)
  - OAuth2 `scope` / `scp` claims -> `SCOPE_<scope>` for service-to-service `client_credentials` tokens
- **`JwtAudienceValidator` & `PlatformJwtValidators`**: Validates issuer (`iss`) and optional expected audience (`ecommerce.security.jwt.expected-audience`).
- **`SecurityContextHelper` & `CurrentUser`**: Extracts the verified subject (`sub`), username/email, and roles solely from Spring Security's validated `Authentication` / `Jwt`—never from client-supplied headers.

### 3.2 Servlet Services (`com.ecommerce.common.security.servlet`)
Activated when `@ConditionalOnWebApplication(type = SERVLET)`:
- `KeycloakJwtAuthenticationConverter` (auto-configured `JwtAuthenticationConverter`)
- `ProblemDetailAuthenticationEntryPoint` (`401 Unauthorized` RFC 9457 JSON with `errorCode = "UNAUTHORIZED"` and `correlationId`)
- `ProblemDetailAccessDeniedHandler` (`403 Forbidden` RFC 9457 JSON with `errorCode = "FORBIDDEN"` and `correlationId`)

### 3.3 Reactive Gateway (`com.ecommerce.common.security.reactive`)
Activated when `@ConditionalOnWebApplication(type = REACTIVE)` for `api-gateway`:
- `ReactiveKeycloakJwtAuthenticationConverter` (`Converter<Jwt, Mono<AbstractAuthenticationToken>>`)
- `ReactiveProblemDetailServerAuthenticationEntryPoint` (`401` RFC 9457 JSON)
- `ReactiveProblemDetailServerAccessDeniedHandler` (`403` RFC 9457 JSON)

---

## 4. API Gateway Edge Policy (`services/api-gateway`)

Implemented in [GatewaySecurityConfig.java](file:///d:/data/Doc/.content/e-com/backend/services/api-gateway/src/main/java/com/ecommerce/gateway/shared/configuration/GatewaySecurityConfig.java) and [application.yml](file:///d:/data/Doc/.content/e-com/backend/services/api-gateway/src/main/resources/application.yml):

### 4.1 Route Access Control
- **Denied at Edge (`denyAll`)**: `/internal/**` (never routed externally).
- **Public Read & Webhook Routes (`permitAll`)**:
  - `GET /api/v1/products/**`, `GET /api/v1/categories/**`, `GET /api/v1/search/**`, `GET /api/v1/reviews/**`
  - `POST /api/v1/webhooks/payments/**` (cryptographically verified in `payment-service`)
  - `/actuator/health/**`, `/actuator/info`, `/actuator/prometheus`, `/v3/api-docs/**`, `/swagger-ui.html`, `/swagger-ui/**`, `OPTIONS /**`
- **Restricted Operational Routes**: `/api/v1/admin/**` and `/api/v1/notifications/**` require `ADMIN` or `SUPPORT`.
- **Authenticated Default**: All other `/api/v1/**` routes require a valid Keycloak JWT.

### 4.2 Edge Hardening Filters
- **Explicit CORS (`GatewayCorsProperties`)**: Driven by `ecommerce.gateway.cors.allowed-origins` (`CORS_ALLOWED_ORIGINS`, default `http://localhost:3000,http://127.0.0.1:3000`), explicitly forbidding `*` when `allowCredentials = true`. ArchUnit also forbids `@CrossOrigin("*")` in downstream controllers.
- **Header Sanitization (`CorrelationIdWebFilter`)**: Validates/generates `X-Correlation-Id` and strips untrusted client-supplied headers (`X-Internal-User-Id`, `X-Internal-Roles`, `X-Forwarded-User`, and `Cookie` via gateway `RemoveRequestHeader=Cookie`).
- **Rate Limiting (`GatewayRateLimitConfiguration`)**: Per-route Redis `RequestRateLimiter` keyed by authenticated principal (`user:<sub_or_name>`) or client IP (`ip:<addr>`), with a `NoOpRedisConfigRateLimiter` fallback when Redis is excluded in the `test` profile.
- **Request Payload Limit (`RequestSizeLimitWebFilter`)**: Rejects requests exceeding `ecommerce.gateway.request-limits.max-content-length-bytes` (default `2097152` bytes / 2 MiB) with RFC 9457 `413 Content Too Large`.
- **Circuit Breaker Fallback (`GatewayFallbackController`)**: Returns RFC 9457 `503 Service Unavailable` when downstream services trip Resilience4j circuit breakers.

---

## 5. Defense-in-Depth & Resource Ownership

Security is enforced at **both** `api-gateway` and each individual microservice:

1. Every downstream service configures stateless `SecurityFilterChain` (`SessionCreationPolicy.STATELESS`, CSRF disabled for bearer APIs) as an **OAuth2 Resource Server** with `@EnableWebSecurity` and `@EnableMethodSecurity`.
2. **Resource Ownership Checks**: Controllers/application handlers (`CustomerProfileController`, `CartController`, `OrderController`, etc.) read `SecurityContextHelper.requireSubject()` so a `CUSTOMER` can only read or mutate their own resources, and a `SELLER` can only mutate products matching their `sellerId`.
3. **ArchUnit Security Rules** (`integration-tests/architecture-tests`): Enforce no `@CrossOrigin("*")` wildcard origins, `@RestController` strictly in `..api..`, security annotations strictly in `..configuration..` or `..infrastructure..`, and zero `org.springframework.security..` imports in `..domain..`.

---

## 6. Service-to-Service & Webhook Verification

- **Service-to-Service (`/internal/v1/**`)**: Uses **OAuth2 Client Credentials** (`ecommerce-service-client`, `grant_type=client_credentials`) carrying `SCOPE_*` authorities extracted by `KeycloakJwtGrantedAuthoritiesConverter`.
- **External Webhooks (`POST /api/v1/webhooks/payments/**`)**: Bypass JWT auth at the gateway and verify provider HMAC-SHA256 signatures (constant-time `MessageDigest.isEqual`) + replay timestamp windows + idempotent event deduplication inside `payment-service` / `shipping-service`.

---

## 7. Secrets, Logging & Security Testing

- **No hardcoded production secrets**: All credentials and endpoints use `${ENV_VAR:local_dev_default}` placeholders.
- **PII Protection**: Never log raw JWTs, passwords, payment tokens, or full customer PII in structured JSON logs.
- **Automated Security Testing**: `shared/common-security-test` (`TestJwtFactory`, `@WithMockCustomer`, `@WithMockSeller`, `@WithMockSupport`, `@WithMockAdmin`, `@WithPlatformUser`) verifies `401`, `403`, and `200` behavior across `api-gateway` WebFlux tests and downstream service MockMvc suites.
