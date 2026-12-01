package com.ecommerce.promotion.campaign.api;

import com.ecommerce.promotion.campaign.application.PromotionApplicationService;
import com.ecommerce.promotion.campaign.domain.PromoCampaign;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Promotion REST API baseline for listing active campaigns.
 */
@RestController
@RequestMapping("/api/v1/promotions")
public class PromotionController {

    private final PromotionApplicationService promotionService;

    public PromotionController(PromotionApplicationService promotionService) {
        this.promotionService = promotionService;
    }

    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'SUPPORT', 'ADMIN')")
    public List<PromoSummaryResponse> listActive() {
        return promotionService.listCampaigns().stream()
                .map(PromoSummaryResponse::from)
                .toList();
    }

    public record PromoSummaryResponse(
            String code,
            BigDecimal discountAmount,
            int maxRedemptions,
            int currentRedemptions) {

        public static PromoSummaryResponse from(PromoCampaign campaign) {
            return new PromoSummaryResponse(
                    campaign.getCode(),
                    campaign.getDiscountAmount(),
                    campaign.getMaxRedemptions(),
                    campaign.getCurrentRedemptions());
        }
    }
}
