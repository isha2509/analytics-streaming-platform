package com.analyticsstreaming.api.schema;

import java.time.Instant;

/** One stored per-minute count for a campaign, as the stream job would write it. */
public record MinuteCount(Instant minute, long clicks, long clickToBasket) {
}
