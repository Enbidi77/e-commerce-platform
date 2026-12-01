package com.ecommerce.review.review.infrastructure;

import com.ecommerce.review.review.domain.ProductReview;
import com.ecommerce.review.review.domain.ReviewRepository;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory review adapter; replaced by PostgreSQL/JPA in Phase 4.
 */
@Repository
public class InMemoryReviewRepository implements ReviewRepository {

    private final Map<String, ProductReview> store = new ConcurrentHashMap<>();

    @Override
    public List<ProductReview> findByProductId(String productId) {
        return store.values().stream()
                .filter(review -> review.getProductId().equals(productId))
                .toList();
    }

    @Override
    public ProductReview save(ProductReview review) {
        store.put(review.getReviewId(), review);
        return review;
    }
}
