package com.analyticsstreaming.api.schema;

import java.util.List;

/** Body of the ingest API, as received; IngestValidator checks and converts it. */
public record IngestRequest(List<Row> rows) {

    public record Row(String minute, Long clicks, Long clickToBasket) {
    }
}
