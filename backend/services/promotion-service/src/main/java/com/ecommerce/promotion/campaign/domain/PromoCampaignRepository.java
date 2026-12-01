package com.ecommerce.promotion.campaign.domain;

import java.util.List;

/**
 * Domain repository port for promotion campaign queries.
 */
public interface PromoCampaignRepository {

    List<PromoCampaign> findAll();

    PromoCampaign save(PromoCampaign campaign);
}
