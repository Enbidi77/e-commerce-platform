package com.ecommerce.customer.profile.api;

import com.ecommerce.common.security.CurrentUser;
import com.ecommerce.common.security.SecurityContextHelper;
import com.ecommerce.customer.profile.application.CustomerProfileService;
import com.ecommerce.customer.profile.domain.CustomerProfile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer profile REST API baseline reading authenticated subject strictly from SecurityContext.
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
    public CustomerSummaryResponse currentCustomer() {
        CurrentUser currentUser = SecurityContextHelper.requireCurrentUser();
        String subject = currentUser.subject();
        String resolvedEmail = (currentUser.email() != null && !currentUser.email().isBlank())
                ? currentUser.email()
                : subject + "@ecommerce.local";
        String displayName = (currentUser.username() != null && !currentUser.username().isBlank())
                ? currentUser.username()
                : subject;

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
