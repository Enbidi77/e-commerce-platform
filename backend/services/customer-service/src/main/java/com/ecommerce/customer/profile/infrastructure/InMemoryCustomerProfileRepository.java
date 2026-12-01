package com.ecommerce.customer.profile.infrastructure;

import com.ecommerce.customer.profile.domain.CustomerProfile;
import com.ecommerce.customer.profile.domain.CustomerProfileRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory adapter for customer profiles; replaced by PostgreSQL/JPA persistence in Phase 2.
 */
@Repository
public class InMemoryCustomerProfileRepository implements CustomerProfileRepository {

    private final Map<String, CustomerProfile> store = new ConcurrentHashMap<>();

    @Override
    public Optional<CustomerProfile> findByKeycloakSubject(String keycloakSubject) {
        return Optional.ofNullable(store.get(keycloakSubject));
    }

    @Override
    public CustomerProfile save(CustomerProfile profile) {
        store.put(profile.getKeycloakSubject(), profile);
        return profile;
    }
}
