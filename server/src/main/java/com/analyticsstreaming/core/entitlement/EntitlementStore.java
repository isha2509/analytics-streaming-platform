package com.analyticsstreaming.core.entitlement;

/** Which campaigns a user may see. In memory today; a DynamoDB or RDS version can replace it without other changes. */
public interface EntitlementStore {

    boolean canAccess(String userId, String campaignId);
}
