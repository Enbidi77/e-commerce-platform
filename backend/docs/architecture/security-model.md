# Security Model

This document defines authentication, authorization, service-to-service trust, defense-in-depth, and external webhook verification for the E-Commerce Microservices Platform.

---

## 1. Identity & Authentication (Keycloak OAuth2 / OIDC)

- **Identity Provider**: **Keycloak** serves as the centralized OAuth2 / OpenID Connect (OIDC) Authorization Server.
- **No `identity-integration` pass-through service**: User registration/login flows, token issuance, JWKS key rotation, and MFA live in Keycloak. `customer-service` stores business-level customer profiles and shipping addresses keyed by the immutable JWT `sub` claim.
- **Token Format**: Signed JWT access tokens (`RS256` / JWKS discovery via `spring.security.oauth2.resourceserver.jwt.issuer-uri` or `jwk-set-uri`).
- **Role Claims**: Standard realm/client roles mapped into Spring Security `GrantedAuthority` instances with the `ROLE_` prefix (`ROLE_CUSTOMER`, `ROLE_SELLER`, `ROLE_SUPPORT`, `ROLE_ADMIN`).

---

## 2. Role-Based Access Control (RBAC)

| Role | Intended Persona | Allowed Capabilities |
| --- | --- | --- |
| `CUSTOMER` | Shoppers | Manage own profile & addresses, manage own cart, place/view/cancel own orders, submit reviews for verified purchases |
| `SELLER` | Marketplace Merchants | Create/update own catalog products & SKUs, view inventory & fulfillment status for own SKUs |
| `SUPPORT` | Customer Support Agents | Read-only lookup of customer orders, shipments, and payment statuses; initiate bounded support actions via `admin-service` |
| `ADMIN` | Platform Operators | Full backoffice administration via `admin-service`, catalog moderation, system-wide overrides, refund approvals, audit review |

---

## 3. Defense-in-Depth & Resource Ownership

Security is enforced at **both** the edge and each individual microservice—never solely at `api-gateway`:

1. **Edge (`api-gateway`)**:
   - Validates JWT signature, expiration (`exp`), and issuer (`iss`).
   - Rejects unauthenticated requests to protected routes with `401 Unauthorized` (RFC 9457 Problem Details).
   - Applies edge rate limiting and strips untrusted client-supplied internal headers (e.g., overwrites `X-Correlation-Id` if invalid, strips any forged internal auth headers).
2. **Downstream Services (Every Microservice)**:
   - Each service is also configured as an **OAuth2 Resource Server** validating the forwarded Bearer JWT independently (zero-trust internal boundary).
   - Method-level security (`@PreAuthorize`) enforces coarse RBAC roles.
   - **Resource Ownership Checks**: A `CUSTOMER` token grants access *only* to resources whose `ownerId` / `customerId` matches the authenticated `jwt.getSubject()` (unless overridden by `ADMIN` or `SUPPORT` read rules where explicitly permitted). A `SELLER` may mutate only products belonging to their `sellerId`.
3. **Public Endpoints**:
   - Strictly limited to public catalog browsing, search (`GET /api/v1/products/**`, `GET /api/v1/search/**`), public review reads, webhook endpoints (protected by HMAC signature verification instead of JWT), and Actuator liveness/readiness probes (restricted from public internet ingress).

---

## 4. Service-to-Service Authentication (OAuth2 Client Credentials)

- **User-context propagation**: When `order-service` calls `customer-service` or `cart-service` on behalf of a logged-in shopper, it propagates the validated caller context or exchanges/forwards the Bearer token safely within the internal mesh.
- **Background / System calls**: Asynchronous outbox workers, scheduled Saga recovery jobs, or internal service-to-service endpoints (`/internal/v1/**`) authenticate using **OAuth2 Client Credentials** (`grant_type=client_credentials`) with dedicated Keycloak service clients (e.g., `order-service-client`) and narrow internal scopes (e.g., `internal.inventory.write`, `internal.payment.authorize`).
- **Network Isolation**: `/internal/v1/**` routes are **never exposed** through `api-gateway` external ingress.

---

## 5. External Webhook Verification

Payment gateways (`payment-service`) and shipping carriers (`shipping-service`) invoke webhooks without user JWTs:

1. **Cryptographic Signature Verification**: Every webhook endpoint must verify the provider's HMAC-SHA256 (or asymmetric) signature header against a secret stored in environment/secret management using constant-time comparison (`MessageDigest.isEqual`).
2. **Replay Protection**: Reject stale timestamps beyond a strict tolerance window (e.g., 5 minutes) and deduplicate webhook event IDs in PostgreSQL.
3. **Fail-Closed**: Unverified or malformed webhook payloads return `401`/`400` without mutating state.

---

## 6. Secrets & Transport Hygiene

- **No hardcoded production secrets**: `application.yml` files use `${ENV_VAR:local_dev_default}` placeholders only for local/test convenience; production injects secrets via Kubernetes Secrets / Vault / external secret store.
- **PII Protection**: Never log raw JWTs, passwords, payment card tokens, full street addresses, or emails in structured logs (`common-observability` logging guidelines).
- **Testing**: `shared/common-security-test` provides reusable JWT mock helpers for `CUSTOMER`, `SELLER`, `SUPPORT`, and `ADMIN` roles so every controller security boundary is tested in automated integration tests.
