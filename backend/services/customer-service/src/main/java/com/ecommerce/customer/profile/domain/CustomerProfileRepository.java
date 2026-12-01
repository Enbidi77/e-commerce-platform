package com.ecommerce.customer.profile.domain;

import java.util.Optional;

/**
 * Domain repository port for customer profile persistence.
 */
public interface CustomerProfileRepository {

    Optional<CustomerProfile> findByKeycloakSubject(String keycloakSubject);

    CustomerProfile save(CustomerProfile profile);
}
