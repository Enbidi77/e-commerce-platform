package com.ecommerce.common.security.servlet;

import com.ecommerce.common.security.KeycloakJwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

/**
 * Servlet {@link JwtAuthenticationConverter} preconfigured to extract Keycloak
 * {@code realm_access.roles}, optional client roles, and OAuth2 scopes.
 */
public class KeycloakJwtAuthenticationConverter extends JwtAuthenticationConverter {

    public KeycloakJwtAuthenticationConverter(KeycloakJwtGrantedAuthoritiesConverter authoritiesConverter) {
        setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        setPrincipalClaimName("sub");
    }
}
