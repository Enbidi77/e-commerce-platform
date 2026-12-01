package com.ecommerce.review.review.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ProductReviewTest {

    @Test
    void supportsModerationLifecycleFromPendingToApproved() {
        ProductReview review = new ProductReview("rev-1", "prod-1", "cust-1", 5, true);

        assertThat(review.getStatus()).isEqualTo(ProductReview.ModerationStatus.PENDING);
        review.approve();
        assertThat(review.getStatus()).isEqualTo(ProductReview.ModerationStatus.APPROVED);
        assertThat(review.isVerifiedPurchase()).isTrue();
    }

    @Test
    void rejectsRatingOutsideOneToFiveRange() {
        assertThatThrownBy(() -> new ProductReview("rev-2", "prod-1", "cust-1", 6, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("between 1 and 5");
    }
}
