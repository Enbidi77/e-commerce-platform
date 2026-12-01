package com.ecommerce.promotion.campaign.application;

import com.ecommerce.promotion.campaign.domain.PromoCampaign;
import com.ecommerce.promotion.campaign.domain.PromoCampaignRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Application service for promotional campaign queries and discount evaluation.
 */
@Service
public class PromotionApplicationService {

    private final PromoCampaignRepository repository;

    public PromotionApplicationService(PromoCampaignRepository repository) {
        this.repository = repository;
    }

    public List<PromoCampaign> listCampaigns() {
        return repository.findAll();
    }
}
