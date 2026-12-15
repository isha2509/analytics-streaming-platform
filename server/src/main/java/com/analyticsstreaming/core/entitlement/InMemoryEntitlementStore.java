package com.analyticsstreaming.core.entitlement;

import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class InMemoryEntitlementStore implements EntitlementStore {

    // Demo users. The brand runs campaigns on two marketplaces; each marketplace user sees only its own.
    private static final Map<String, Set<String>> CAMPAIGNS_BY_USER = Map.of(
            "brand-user", Set.of("amazon-product", "flipkart-product"),
            "flipkart-user", Set.of("flipkart-product"),
            "myntra-user", Set.of("myntra-product"));

    @Override
    public boolean canAccess(String userId, String campaignId) {
        return CAMPAIGNS_BY_USER.getOrDefault(userId, Set.of()).contains(campaignId);
    }
}
