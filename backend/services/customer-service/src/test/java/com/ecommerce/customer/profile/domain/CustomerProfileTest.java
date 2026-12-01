package com.ecommerce.customer.profile.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CustomerProfileTest {

    @Test
    void enforcesOwnershipAgainstKeycloakSubject() {
        CustomerProfile profile = new CustomerProfile(
                "cust-1",
                "sub-abc-123",
                "alice@example.test",
                "Alice");

        assertThat(profile.isOwnedBy("sub-abc-123")).isTrue();
        assertThat(profile.isOwnedBy("sub-other-999")).isFalse();
    }

    @Test
    void rejectsInvalidEmailAddress() {
        assertThatThrownBy(() -> new CustomerProfile(
                "cust-1",
                "sub-abc-123",
                "not-an-email",
                "Alice"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email");
    }
}
