package com.ecommerce.pricing.price.domain;

import java.util.Optional;

/**
 * Domain repository port for price schedule lookups.
 */
public interface PriceQuoteRepository {

    Optional<PriceQuote> findBySkuCode(String skuCode);

    PriceQuote save(PriceQuote quote);
}
