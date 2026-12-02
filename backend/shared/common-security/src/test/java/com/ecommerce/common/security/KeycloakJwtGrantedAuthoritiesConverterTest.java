package com.ecommerce.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class KeycloakJwtGrantedAuthoritiesConverterTest {

    @Test
    void extractsRealmRolesClientRolesAndScopesWithoutDuplicates() {
        KeycloakJwtGrantedAuthoritiesConverter converter =
                new KeycloakJwtGrantedAuthoritiesConverter("ecommerce-gateway");

        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("user-123")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("realm_access", Map.of("roles", List.of("customer", "ROLE_ADMIN", "")))
                .claim("resource_access", Map.of(
                        "ecommerce-gateway", Map.of("roles", List.of("seller", "CUSTOMER")),
                        "other-client", Map.of("roles", List.of("ignored-role"))))
                .claim("scope", "openid profile orders.read")
                .claim("scp", List.of("inventory.write"))
                .build();

        Collection<GrantedAuthority> authorities = converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder(
                        "ROLE_CUSTOMER",
                        "ROLE_ADMIN",
                        "ROLE_SELLER",
                        "SCOPE_openid",
                        "SCOPE_profile",
                        "SCOPE_orders.read",
                        "SCOPE_inventory.write");
    }

    @Test
    void handlesMissingClaimsAndNullJwtGracefully() {
        KeycloakJwtGrantedAuthoritiesConverter converter = new KeycloakJwtGrantedAuthoritiesConverter();

        assertThat(converter.convert(null)).isEmpty();

        Jwt minimal = Jwt.withTokenValue("tok")
                .header("alg", "none")
                .subject("svc-1")
                .build();
        assertThat(converter.convert(minimal)).isEmpty();
    }
}
