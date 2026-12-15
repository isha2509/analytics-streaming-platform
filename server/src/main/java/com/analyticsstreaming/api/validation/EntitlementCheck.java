package com.analyticsstreaming.api.validation;

import com.analyticsstreaming.api.error.ApiException;
import com.analyticsstreaming.core.entitlement.EntitlementStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Step 2 of every API: may this user see this campaign? */
@Component
public class EntitlementCheck {

    private static final Logger LOG = LoggerFactory.getLogger(EntitlementCheck.class);

    private final EntitlementStore store;

    public EntitlementCheck(EntitlementStore store) {
        this.store = store;
    }

    public void check(String userId, String campaignId) {
        if (!store.canAccess(userId, campaignId)) {
            LOG.warn("User {} is not entitled to campaign {}", userId, campaignId);
            throw ApiException.notEntitled(campaignId);
        }
        LOG.debug("User {} is entitled to campaign {}", userId, campaignId);
    }
}
