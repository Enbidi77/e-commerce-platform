package com.ecommerce.customer.profile.domain;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Domain aggregate baseline representing a customer profile linked to a Keycloak {@code sub}.
 */
public final class CustomerProfile {

    private static final Pattern BASIC_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String customerId;
    private final String keycloakSubject;
    private final String email;
    private final String displayName;

    public CustomerProfile(String customerId, String keycloakSubject, String email, String displayName) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId must not be blank");
        }
        if (keycloakSubject == null || keycloakSubject.isBlank()) {
            throw new IllegalArgumentException("keycloakSubject must not be blank");
        }
        if (email == null || !BASIC_EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("email must be valid");
        }
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
        this.customerId = customerId;
        this.keycloakSubject = keycloakSubject;
        this.email = email;
        this.displayName = displayName;
    }

    public boolean isOwnedBy(String subject) {
        return Objects.equals(this.keycloakSubject, subject);
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getKeycloakSubject() {
        return keycloakSubject;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }
}
