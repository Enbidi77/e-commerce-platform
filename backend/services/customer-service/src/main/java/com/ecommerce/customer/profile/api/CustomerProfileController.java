package com.ecommerce.customer.profile.api;

import com.ecommerce.customer.profile.application.CustomerProfileService;
import com.ecommerce.customer.profile.domain.CustomerProfile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer profile REST API baseline backed by Keycloak JWT subject identity.
 */
@RestController
@RequestMapping("/api/v1/customers")
public class CustomerProfileController {

    private final CustomerProfileService profileService;

    public CustomerProfileController(CustomerProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SELLER', 'SUPPORT', 'ADMIN')")
    public CustomerSummaryResponse currentCustomer(@AuthenticationPrincipal Jwt jwt) {
        String subject = jwt.getSubject();
        String email = jwt.getClaimAsString("email");
        String resolvedEmail = (email != null && !email.isBlank()) ? email : subject + "@ecommerce.local";
        String preferredUsername = jwt.getClaimAsString("preferred_username");
        String displayName = (preferredUsername != null && !preferredUsername.isBlank()) ? preferredUsername : subject;

        CustomerProfile profile = profileService.getOrInitializeProfile(subject, resolvedEmail, displayName);
        return new CustomerSummaryResponse(
                profile.getCustomerId(),
                profile.getKeycloakSubject(),
                profile.getEmail(),
                profile.getDisplayName());
    }

    public record CustomerSummaryResponse(
            String customerId,
            String keycloakSubject,
            String email,
            String displayName) {
    }
}
