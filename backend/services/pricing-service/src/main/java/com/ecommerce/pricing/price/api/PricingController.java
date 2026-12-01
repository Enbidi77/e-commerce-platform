package com.ecommerce.pricing.price.api;

import com.ecommerce.pricing.price.application.PricingApplicationService;
import com.ecommerce.pricing.price.domain.PriceQuote;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Pricing REST API baseline returning BigDecimal price quotes.
 */
@RestController
@RequestMapping("/api/v1/pricing")
public class PricingController {

    private final PricingApplicationService pricingService;

    public PricingController(PricingApplicationService pricingService) {
        this.pricingService = pricingService;
    }

    @GetMapping("/{skuCode}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SELLER', 'SUPPORT', 'ADMIN')")
    public ResponseEntity<PriceQuoteResponse> getQuote(@PathVariable String skuCode) {
        return pricingService.findQuote(skuCode)
                .map(PriceQuoteResponse::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record PriceQuoteResponse(
            String skuCode,
            BigDecimal unitAmount,
            String currency) {

        public static PriceQuoteResponse from(PriceQuote quote) {
            return new PriceQuoteResponse(quote.skuCode(), quote.unitAmount(), quote.currency());
        }
    }
}
