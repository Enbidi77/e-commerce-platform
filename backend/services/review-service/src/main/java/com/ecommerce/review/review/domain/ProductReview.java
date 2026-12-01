package com.ecommerce.review.review.domain;

/**
 * Domain aggregate baseline for product reviews enforcing rating bounds (1..5) and moderation states.
 */
public final class ProductReview {

    private final String reviewId;
    private final String productId;
    private final String authorId;
    private final int rating;
    private final boolean verifiedPurchase;
    private ModerationStatus status;

    public ProductReview(
            String reviewId,
            String productId,
            String authorId,
            int rating,
            boolean verifiedPurchase) {
        if (reviewId == null || reviewId.isBlank()) {
            throw new IllegalArgumentException("reviewId must not be blank");
        }
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("productId must not be blank");
        }
        if (authorId == null || authorId.isBlank()) {
            throw new IllegalArgumentException("authorId must not be blank");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("rating must be between 1 and 5");
        }
        this.reviewId = reviewId;
        this.productId = productId;
        this.authorId = authorId;
        this.rating = rating;
        this.verifiedPurchase = verifiedPurchase;
        this.status = ModerationStatus.PENDING;
    }

    public void approve() {
        this.status = ModerationStatus.APPROVED;
    }

    public void reject() {
        this.status = ModerationStatus.REJECTED;
    }

    public String getReviewId() {
        return reviewId;
    }

    public String getProductId() {
        return productId;
    }

    public String getAuthorId() {
        return authorId;
    }

    public int getRating() {
        return rating;
    }

    public boolean isVerifiedPurchase() {
        return verifiedPurchase;
    }

    public ModerationStatus getStatus() {
        return status;
    }

    public enum ModerationStatus {
        PENDING,
        APPROVED,
        REJECTED
    }
}
