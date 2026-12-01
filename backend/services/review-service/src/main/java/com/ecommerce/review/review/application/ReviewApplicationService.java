package com.ecommerce.review.review.application;

import com.ecommerce.review.review.domain.ProductReview;
import com.ecommerce.review.review.domain.ReviewRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Application service for product review reads and moderation actions.
 */
@Service
public class ReviewApplicationService {

    private final ReviewRepository repository;

    public ReviewApplicationService(ReviewRepository repository) {
        this.repository = repository;
    }

    public List<ProductReview> listApprovedReviews(String productId) {
        return repository.findByProductId(productId).stream()
                .filter(review -> review.getStatus() == ProductReview.ModerationStatus.APPROVED)
                .toList();
    }
}
