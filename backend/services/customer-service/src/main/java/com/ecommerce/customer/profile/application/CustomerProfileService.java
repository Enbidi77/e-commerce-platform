package com.ecommerce.customer.profile.application;

import com.ecommerce.customer.profile.domain.CustomerProfile;
import com.ecommerce.customer.profile.domain.CustomerProfileRepository;
import org.springframework.stereotype.Service;

/**
 * Application use-case service for customer profile lookup and onboarding baseline.
 */
@Service
public class CustomerProfileService {

    private final CustomerProfileRepository profileRepository;

    public CustomerProfileService(CustomerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public CustomerProfile getOrInitializeProfile(String subject, String email, String displayName) {
        return profileRepository.findByKeycloakSubject(subject)
                .orElseGet(() -> profileRepository.save(
                        new CustomerProfile("cust-" + subject, subject, email, displayName)));
    }
}
