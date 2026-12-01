# ADR-005: Security Architecture with Keycloak OAuth2/OIDC & Defense-in-Depth

- **Status**: Accepted
- **Date**: 2026-12-01
- **Context**: Securing external customer/seller/admin APIs, internal service-to-service communication, and third-party payment/carrier webhooks across 14 microservices.

## Decision

1. **Centralized IdP via Keycloak**:
   - Keycloak handles user authentication, password/MFA policies, OIDC login, JWT issuance (`RS256`), and service client credentials—eliminating any need for a custom `identity-integration` microservice.
2. **Defense-in-Depth (Gateway + Every Downstream Service)**:
   - Both `api-gateway` and every downstream microservice act as Spring Security **OAuth2 Resource Servers** validating JWT signatures, issuer, and expiration.
   - Roles (`CUSTOMER`, `SELLER`, `SUPPORT`, `ADMIN`) are mapped to `ROLE_*` authorities and enforced with `@PreAuthorize` plus explicit **resource ownership checks** (`jwt.getSubject()` == resource `customerId`/`sellerId`).
3. **Service-to-Service Authorization**:
   - Background/system calls and `/internal/v1/**` endpoints use **OAuth2 Client Credentials** with scoped service accounts; `/internal/v1/**` is never routed externally by `api-gateway`.
4. **Webhook Signature Verification**:
   - External payment and carrier webhooks bypass JWT auth and instead validate cryptographic HMAC signatures + replay timestamp windows before persisting or emitting events.
5. **Standardized Security Test Support**:
   - `shared/common-security-test` provides shared JWT test builders/annotations for all four roles (`CUSTOMER`, `SELLER`, `SUPPORT`, `ADMIN`) so security tests remain uniform across services.

## Alternatives Considered

- **Gateway-Only Auth (Trusting Plain `X-User-Id` Headers Downstream)**: Rejected because any misconfigured internal route or lateral network access would allow header spoofing without cryptographic verification.
- **Custom Auth Microservice**: Rejected because maintaining custom password hashing, token rotation, and OIDC flows duplicates Keycloak's battle-tested capabilities.

## Consequences

### Positive
- Zero-trust verification across services; compromised or bypassed gateway rules cannot impersonate users downstream.
- Clean separation between authentication identity (Keycloak `sub`) and domain profile data (`customer-service`).

### Negative / Trade-offs
- Every service requires JWKS/issuer configuration in `application.yml` and test security scaffolding (`common-security-test`).
- Local development requires a running Keycloak instance (or `test` profile JWT mock/test decoder for fast unit/slice tests).
