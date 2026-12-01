package com.ecommerce.review.review.domain;

import java.util.List;

/**
 * Domain repository port for product reviews.
 */
public interface ReviewRepository {

    List<ProductReview> findByProductId(String productId);

    ProductReview save(ProductReview review);
}
