package com.ecommerce.promotion.campaign.infrastructure;

import com.ecommerce.promotion.campaign.domain.PromoCampaign;
import com.ecommerce.promotion.campaign.domain.PromoCampaignRepository;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Phase 1 in-memory promotion adapter; replaced by PostgreSQL/JPA in Phase 2/3.
 */
@Repository
public class InMemoryPromoCampaignRepository implements PromoCampaignRepository {

    private final Map<String, PromoCampaign> store = new ConcurrentHashMap<>();

    @Override
    public List<PromoCampaign> findAll() {
        return List.copyOf(store.values());
    }

    @Override
    public PromoCampaign save(PromoCampaign campaign) {
        store.put(campaign.getCode(), campaign);
        return campaign;
    }
}
