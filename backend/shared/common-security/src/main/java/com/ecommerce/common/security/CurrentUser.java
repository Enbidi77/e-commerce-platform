package com.ecommerce.common.security;

import java.util.Objects;
import java.util.Set;

/**
 * Immutable authenticated principal snapshot derived strictly from the validated JWT
 * and Spring Security context (never from client-supplied identity headers).
 */
public record CurrentUser(
        String subject,
        String username,
        String email,
        Set<String> roles,
        Set<String> scopes) {

    public CurrentUser {
        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException("subject must not be blank");
        }
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
    }

    public boolean hasRole(PlatformRole role) {
        Objects.requireNonNull(role, "role must not be null");
        return roles.contains(role.name()) || roles.contains(role.authority());
    }

    public boolean hasScope(String scope) {
        return scope != null && scopes.contains(scope);
    }

    public boolean isCustomer() {
        return hasRole(PlatformRole.CUSTOMER);
    }

    public boolean isSeller() {
        return hasRole(PlatformRole.SELLER);
    }

    public boolean isSupport() {
        return hasRole(PlatformRole.SUPPORT);
    }

    public boolean isAdmin() {
        return hasRole(PlatformRole.ADMIN);
    }
}
