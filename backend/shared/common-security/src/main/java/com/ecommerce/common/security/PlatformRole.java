package com.ecommerce.common.security;

import java.util.Locale;
import java.util.Optional;

/**
 * Canonical RBAC roles issued by Keycloak for the e-commerce platform.
 */
public enum PlatformRole {
    CUSTOMER,
    SELLER,
    SUPPORT,
    ADMIN;

    public String authority() {
        return PlatformAuthorities.ROLE_PREFIX + name();
    }

    public static Optional<PlatformRole> fromName(String rawRole) {
        if (rawRole == null || rawRole.isBlank()) {
            return Optional.empty();
        }
        String normalized = rawRole.trim().toUpperCase(Locale.ROOT);
        if (normalized.startsWith(PlatformAuthorities.ROLE_PREFIX)) {
            normalized = normalized.substring(PlatformAuthorities.ROLE_PREFIX.length());
        }
        for (PlatformRole role : values()) {
            if (role.name().equals(normalized)) {
                return Optional.of(role);
            }
        }
        return Optional.empty();
    }
}
