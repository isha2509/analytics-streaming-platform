package com.analyticsstreaming.api.handlers;

import com.analyticsstreaming.api.query.ClickToBasketQuery;
import com.analyticsstreaming.api.query.PageCursor;
import com.analyticsstreaming.api.schema.ApiResponse;
import com.analyticsstreaming.api.schema.ClickToBasketResult;
import com.analyticsstreaming.api.schema.ClickToBasketRow;
import com.analyticsstreaming.api.validation.ClickToBasketValidator;
import com.analyticsstreaming.api.validation.EntitlementCheck;
import com.analyticsstreaming.api.validation.HeaderAuthenticator;
import com.analyticsstreaming.core.datasource.ClickToBasketDataSource;
import java.util.Map;
import org.springframework.stereotype.Component;

/** GET click-to-basket: customers who added the advertised product to cart after clicking the ad, per time bucket. */
@Component
public class ClickToBasketHandler extends ApiHandler<Map<String, String>, ClickToBasketQuery, ClickToBasketResult> {

    private final ClickToBasketValidator validator;
    private final ClickToBasketDataSource dataSource;

    public ClickToBasketHandler(HeaderAuthenticator authenticator, EntitlementCheck entitlementCheck,
                                ClickToBasketValidator validator, ClickToBasketDataSource dataSource) {
        super(authenticator, entitlementCheck);
        this.validator = validator;
        this.dataSource = dataSource;
    }

    @Override
    protected ClickToBasketQuery validate(String campaignId, Map<String, String> params) {
        return validator.validate(campaignId, params);
    }

    @Override
    protected ApiResponse<ClickToBasketResult> execute(String campaignId, ClickToBasketQuery query) {
        ClickToBasketDataSource.Page page = dataSource.fetch(query);
        ClickToBasketResult result = new ClickToBasketResult(new ClickToBasketResult.Summary(page.totalClickToBasket()), page.rows());
        return ApiResponse.of(result, page.totalBuckets(), nextCursor(page), query.appliedFilters());
    }

    private static String nextCursor(ClickToBasketDataSource.Page page) {
        if (!page.hasMore()) {
            return null;
        }
        ClickToBasketRow last = page.rows().getLast();
        return PageCursor.encode(last.bucketStart());
    }
}
