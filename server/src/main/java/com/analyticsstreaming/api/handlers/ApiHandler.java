package com.analyticsstreaming.api.handlers;

import com.analyticsstreaming.api.schema.ApiResponse;
import com.analyticsstreaming.api.validation.EntitlementCheck;
import com.analyticsstreaming.api.validation.HeaderAuthenticator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The fixed flow every API runs: authenticate, check entitlement, validate, execute.
 * Steps 1 and 2 are shared; each API supplies steps 3 and 4.
 *
 * @param <I> the input as received
 * @param <Q> the input after validation and defaults
 * @param <R> the result inside the response envelope
 */
public abstract class ApiHandler<I, Q, R> {

    private static final Logger LOG = LoggerFactory.getLogger(ApiHandler.class);

    private final HeaderAuthenticator authenticator;
    private final EntitlementCheck entitlementCheck;

    protected ApiHandler(HeaderAuthenticator authenticator, EntitlementCheck entitlementCheck) {
        this.authenticator = authenticator;
        this.entitlementCheck = entitlementCheck;
    }

    public final ApiResponse<R> handle(String userIdHeader, String campaignId, I input) {
        String userId = authenticator.authenticate(userIdHeader);
        entitlementCheck.check(userId, campaignId);
        Q validInput = validate(campaignId, input);
        ApiResponse<R> response = execute(campaignId, validInput);
        LOG.info("{} served user {} for campaign {}", getClass().getSimpleName(), userId, campaignId);
        return response;
    }

    protected abstract Q validate(String campaignId, I input);

    protected abstract ApiResponse<R> execute(String campaignId, Q validInput);
}
