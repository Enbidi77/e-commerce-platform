package com.ecommerce.review.review.api;

import com.ecommerce.review.review.application.ReviewApplicationService;
import com.ecommerce.review.review.domain.ProductReview;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Review REST API baseline for public approved review listing.
 */
@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {

    private final ReviewApplicationService reviewService;

    public ReviewController(ReviewApplicationService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/products/{productId}")
    public List<ReviewSummaryResponse> listForProduct(@PathVariable String productId) {
        return reviewService.listApprovedReviews(productId).stream()
                .map(ReviewSummaryResponse::from)
                .toList();
    }

    public record ReviewSummaryResponse(
            String reviewId,
            String productId,
            int rating,
            boolean verifiedPurchase) {

        public static ReviewSummaryResponse from(ProductReview review) {
            return new ReviewSummaryResponse(
                    review.getReviewId(),
                    review.getProductId(),
                    review.getRating(),
                    review.isVerifiedPurchase());
        }
    }
}
