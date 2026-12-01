package com.ecommerce.pricing.price.infrastructure;

import com.ecommerce.pricing.price.domain.PriceQuote;
import com.ecommerce.pricing.price.domain.PriceQuoteRepository;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory pricing adapter; replaced by PostgreSQL/JPA in Phase 2.
 */
@Repository
public class InMemoryPriceQuoteRepository implements PriceQuoteRepository {

    private final Map<String, PriceQuote> store = new ConcurrentHashMap<>();

    @Override
    public Optional<PriceQuote> findBySkuCode(String skuCode) {
        return Optional.ofNullable(store.get(skuCode));
    }

    @Override
    public PriceQuote save(PriceQuote quote) {
        store.put(quote.skuCode(), quote);
        return quote;
    }
}
