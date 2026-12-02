package com.ecommerce.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ecommerce.common.observability.BusinessPlatformException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class SecurityContextHelperTest {

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void extractsCurrentUserFromJwtAuthenticationToken() {
        KeycloakJwtGrantedAuthoritiesConverter converter = new KeycloakJwtGrantedAuthoritiesConverter();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "RS256")
                .subject("sub-user-77")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("preferred_username", "customer1")
                .claim("email", "customer1@example.test")
                .claim("realm_access", Map.of("roles", List.of("CUSTOMER")))
                .claim("scope", "orders.write")
                .build();

        JwtAuthenticationToken auth = new JwtAuthenticationToken(jwt, converter.convert(jwt), jwt.getSubject());
        SecurityContextHolder.getContext().setAuthentication(auth);

        CurrentUser user = SecurityContextHelper.requireCurrentUser();
        assertThat(user.subject()).isEqualTo("sub-user-77");
        assertThat(user.username()).isEqualTo("customer1");
        assertThat(user.email()).isEqualTo("customer1@example.test");
        assertThat(user.isCustomer()).isTrue();
        assertThat(user.isAdmin()).isFalse();
        assertThat(user.hasScope("orders.write")).isTrue();
        assertThat(SecurityContextHelper.requireSubject()).isEqualTo("sub-user-77");
    }

    @Test
    void rejectsAnonymousOrMissingAuthenticationWithUnauthorizedException() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anon", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));

        assertThat(SecurityContextHelper.currentUser()).isEmpty();
        assertThatThrownBy(SecurityContextHelper::requireCurrentUser)
                .isInstanceOf(BusinessPlatformException.class)
                .satisfies(ex -> assertThat(((BusinessPlatformException) ex).getStatus())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void parsesPlatformRolesCaseInsensitively() {
        assertThat(PlatformRole.fromName("role_seller")).contains(PlatformRole.SELLER);
        assertThat(PlatformRole.fromName("ADMIN")).contains(PlatformRole.ADMIN);
        assertThat(PlatformRole.fromName("unknown")).isEmpty();
    }
}
