package com.ecommerce.common.security;

import com.ecommerce.common.observability.BusinessPlatformException;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Server-side helper for reading the authenticated {@link CurrentUser} or subject ({@code sub})
 * directly from Spring Security's {@link Authentication}.
 */
public final class SecurityContextHelper {

    private SecurityContextHelper() {
    }

    public static Optional<CurrentUser> currentUser() {
        return fromAuthentication(SecurityContextHolder.getContext().getAuthentication());
    }

    public static CurrentUser requireCurrentUser() {
        return currentUser().orElseThrow(() -> new BusinessPlatformException(
                HttpStatus.UNAUTHORIZED,
                "UNAUTHENTICATED",
                "Authentication Required",
                "An authenticated bearer token is required"));
    }

    public static String requireSubject() {
        return requireCurrentUser().subject();
    }

    public static String requireSubject(Authentication authentication) {
        return fromAuthentication(authentication)
                .map(CurrentUser::subject)
                .orElseThrow(() -> new BusinessPlatformException(
                        HttpStatus.UNAUTHORIZED,
                        "UNAUTHENTICATED",
                        "Authentication Required",
                        "An authenticated bearer token is required"));
    }

    public static Optional<CurrentUser> fromAuthentication(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        Set<String> roles = new LinkedHashSet<>();
        Set<String> scopes = new LinkedHashSet<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority.getAuthority();
            if (value == null || value.isBlank()) {
                continue;
            }
            if (value.startsWith(PlatformAuthorities.ROLE_PREFIX)) {
                roles.add(value.substring(PlatformAuthorities.ROLE_PREFIX.length()));
            } else if (value.startsWith(PlatformAuthorities.SCOPE_PREFIX)) {
                scopes.add(value.substring(PlatformAuthorities.SCOPE_PREFIX.length()));
            }
        }

        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            String subject = jwt.getSubject() != null && !jwt.getSubject().isBlank()
                    ? jwt.getSubject()
                    : authentication.getName();
            if (subject == null || subject.isBlank()) {
                return Optional.empty();
            }
            String username = jwt.getClaimAsString("preferred_username");
            String email = jwt.getClaimAsString("email");
            return Optional.of(new CurrentUser(subject, username, email, roles, scopes));
        }

        String name = authentication.getName();
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new CurrentUser(name, name, null, roles, scopes));
    }
}
