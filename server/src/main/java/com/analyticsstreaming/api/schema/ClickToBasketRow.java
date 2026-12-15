package com.analyticsstreaming.api.schema;

import java.time.Instant;

/** One time bucket of the click-to-basket API. */
public record ClickToBasketRow(Instant bucketStart, long clicks, long clickToBasket, double clickToBasketRate) {

    public static ClickToBasketRow of(Instant bucketStart, long clicks, long clickToBasket) {
        double rate = clicks == 0 ? 0 : Math.round(clickToBasket * 10_000.0 / clicks) / 10_000.0;
        return new ClickToBasketRow(bucketStart, clicks, clickToBasket, rate);
    }
}
