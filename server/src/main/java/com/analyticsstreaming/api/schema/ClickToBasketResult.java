package com.analyticsstreaming.api.schema;

import java.util.List;

/** Result of the click-to-basket API: a total for the whole range plus one page of buckets. */
public record ClickToBasketResult(Summary summary, List<ClickToBasketRow> data) {

    public record Summary(long clickToBasket) {
    }
}
