package com.ecommerce.pricing.price.application;

import com.ecommerce.pricing.price.domain.PriceQuote;
import com.ecommerce.pricing.price.domain.PriceQuoteRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Application service for authoritative SKU price quotes.
 */
@Service
public class PricingApplicationService {

    private final PriceQuoteRepository repository;

    public PricingApplicationService(PriceQuoteRepository repository) {
        this.repository = repository;
    }

    public Optional<PriceQuote> findQuote(String skuCode) {
        return repository.findBySkuCode(skuCode);
    }
}
