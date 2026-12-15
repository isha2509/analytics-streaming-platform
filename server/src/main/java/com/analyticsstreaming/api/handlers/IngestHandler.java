package com.analyticsstreaming.api.handlers;

import com.analyticsstreaming.api.schema.ApiResponse;
import com.analyticsstreaming.api.schema.IngestRequest;
import com.analyticsstreaming.api.schema.MinuteCount;
import com.analyticsstreaming.api.validation.EntitlementCheck;
import com.analyticsstreaming.api.validation.IngestValidator;
import com.analyticsstreaming.api.validation.HeaderAuthenticator;
import com.analyticsstreaming.core.datasource.ClickToBasketDataSource;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** POST click-to-basket: test-only stand-in for the stream job that writes per-minute counts. */
@Component
public class IngestHandler extends ApiHandler<IngestRequest, List<MinuteCount>, List<MinuteCount>> {

    private final IngestValidator validator;
    private final ClickToBasketDataSource dataSource;

    public IngestHandler(HeaderAuthenticator authenticator, EntitlementCheck entitlementCheck,
                         IngestValidator validator, ClickToBasketDataSource dataSource) {
        super(authenticator, entitlementCheck);
        this.validator = validator;
        this.dataSource = dataSource;
    }

    @Override
    protected List<MinuteCount> validate(String campaignId, IngestRequest request) {
        return validator.validate(request);
    }

    @Override
    protected ApiResponse<List<MinuteCount>> execute(String campaignId, List<MinuteCount> minutes) {
        dataSource.save(campaignId, minutes);
        return ApiResponse.of(minutes, minutes.size(), null, Map.of());
    }
}
