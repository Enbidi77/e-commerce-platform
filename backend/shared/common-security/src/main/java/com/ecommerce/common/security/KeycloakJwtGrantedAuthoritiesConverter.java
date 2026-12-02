package com.ecommerce.common.security;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Extracts Spring Security authorities from Keycloak JWTs:
 * <ul>
 *   <li>{@code realm_access.roles} -> {@code ROLE_<UPPERCASE_ROLE>}</li>
 *   <li>optional {@code resource_access.<clientId>.roles} -> {@code ROLE_<UPPERCASE_ROLE>}</li>
 *   <li>OAuth2 {@code scope} / {@code scp} claims -> {@code SCOPE_<scope>} for service-to-service calls</li>
 * </ul>
 */
public class KeycloakJwtGrantedAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final String clientId;

    public KeycloakJwtGrantedAuthoritiesConverter() {
        this(null);
    }

    public KeycloakJwtGrantedAuthoritiesConverter(String clientId) {
        this.clientId = clientId;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        if (jwt == null) {
            return List.of();
        }
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        extractRealmRoles(jwt, authorities);
        extractClientRoles(jwt, authorities);
        extractScopes(jwt, authorities);
        return List.copyOf(authorities);
    }

    private void extractRealmRoles(Jwt jwt, Set<GrantedAuthority> authorities) {
        Object realmAccessObj = jwt.getClaim(PlatformAuthorities.CLAIM_REALM_ACCESS);
        if (realmAccessObj instanceof Map<?, ?> realmAccess) {
            addRolesFromCollection(realmAccess.get(PlatformAuthorities.CLAIM_ROLES), authorities);
        }
    }

    private void extractClientRoles(Jwt jwt, Set<GrantedAuthority> authorities) {
        if (clientId == null || clientId.isBlank()) {
            return;
        }
        Object resourceAccessObj = jwt.getClaim(PlatformAuthorities.CLAIM_RESOURCE_ACCESS);
        if (resourceAccessObj instanceof Map<?, ?> resourceAccess) {
            Object clientObj = resourceAccess.get(clientId);
            if (clientObj instanceof Map<?, ?> clientAccess) {
                addRolesFromCollection(clientAccess.get(PlatformAuthorities.CLAIM_ROLES), authorities);
            }
        }
    }

    private static void addRolesFromCollection(Object rolesObj, Set<GrantedAuthority> authorities) {
        if (!(rolesObj instanceof Collection<?> roles)) {
            return;
        }
        for (Object roleObj : roles) {
            if (roleObj instanceof String roleName && !roleName.isBlank()) {
                String normalized = roleName.trim().toUpperCase(Locale.ROOT);
                String authority = normalized.startsWith(PlatformAuthorities.ROLE_PREFIX)
                        ? normalized
                        : PlatformAuthorities.ROLE_PREFIX + normalized;
                authorities.add(new SimpleGrantedAuthority(authority));
            }
        }
    }

    private static void extractScopes(Jwt jwt, Set<GrantedAuthority> authorities) {
        addScopes(jwt.getClaim(PlatformAuthorities.CLAIM_SCOPE), authorities);
        addScopes(jwt.getClaim(PlatformAuthorities.CLAIM_SCP), authorities);
    }

    private static void addScopes(Object scopeObj, Set<GrantedAuthority> authorities) {
        if (scopeObj instanceof String scopeString && !scopeString.isBlank()) {
            for (String token : scopeString.trim().split("\\s+")) {
                if (!token.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority(PlatformAuthorities.SCOPE_PREFIX + token));
                }
            }
        } else if (scopeObj instanceof Collection<?> scopes) {
            for (Object item : scopes) {
                if (item instanceof String token && !token.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority(PlatformAuthorities.SCOPE_PREFIX + token.trim()));
                }
            }
        }
    }
}
