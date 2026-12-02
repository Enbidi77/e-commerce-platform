package com.ecommerce.common.security.test;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

/**
 * Factory for building realistic Keycloak-shaped {@link Jwt} instances,
 * {@link JwtAuthenticationToken}s, and MockMvc {@link JwtRequestPostProcessor}s in tests.
 */
public final class TestJwtFactory {

    public static final String DEFAULT_ISSUER = "http://localhost:8088/realms/ecommerce";

    private TestJwtFactory() {
    }

    public static Jwt jwt(String subject, PlatformRole... roles) {
        List<String> roleNames = Arrays.stream(roles).map(Enum::name).toList();
        Instant now = Instant.now();
        return Jwt.withTokenValue("mock-jwt-token-" + subject)
                .header("alg", "RS256")
                .header("typ", "JWT")
                .subject(subject)
                .issuer(DEFAULT_ISSUER)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("preferred_username", subject)
                .claim("email", subject + "@example.test")
                .claim("scope", "openid profile email")
                .claim("realm_access", Map.of("roles", roleNames))
                .build();
    }

    public static Collection<GrantedAuthority> authorities(PlatformRole... roles) {
        return Arrays.stream(roles)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role.authority()))
                .toList();
    }

    public static JwtAuthenticationToken authenticationToken(String subject, PlatformRole... roles) {
        Jwt jwt = jwt(subject, roles);
        return new JwtAuthenticationToken(jwt, authorities(roles), subject);
    }

    public static JwtRequestPostProcessor jwtRequest(String subject, PlatformRole... roles) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt(subject, roles))
                .authorities(authorities(roles));
    }

    public static JwtRequestPostProcessor customerRequest(String customerId) {
        return jwtRequest(customerId, PlatformRole.CUSTOMER);
    }

    public static JwtRequestPostProcessor sellerRequest(String sellerId) {
        return jwtRequest(sellerId, PlatformRole.SELLER);
    }

    public static JwtRequestPostProcessor supportRequest(String supportId) {
        return jwtRequest(supportId, PlatformRole.SUPPORT);
    }

    public static JwtRequestPostProcessor adminRequest(String adminId) {
        return jwtRequest(adminId, PlatformRole.ADMIN);
    }

    public static Jwt serviceClientJwt(String clientId, String... scopes) {
        Instant now = Instant.now();
        String scopeClaim = String.join(" ", scopes);
        return Jwt.withTokenValue("mock-s2s-jwt-" + clientId)
                .header("alg", "RS256")
                .header("typ", "JWT")
                .subject("service-account-" + clientId)
                .issuer(DEFAULT_ISSUER)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .claim("azp", clientId)
                .claim("client_id", clientId)
                .claim("scope", scopeClaim)
                .build();
    }

    public static JwtRequestPostProcessor serviceClientRequest(String clientId, String... scopes) {
        Collection<GrantedAuthority> scopeAuthorities = Arrays.stream(scopes)
                .map(scope -> (GrantedAuthority) new SimpleGrantedAuthority("SCOPE_" + scope))
                .toList();
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(serviceClientJwt(clientId, scopes))
                .authorities(scopeAuthorities);
    }
}
