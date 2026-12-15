package com.analyticsstreaming.api.query;

import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

/**
 * Opaque paging token: the start of the last bucket returned, base64url encoded.
 * Paging by time (not offset) keeps pages stable while new minutes keep arriving.
 */
public final class PageCursor {

    private PageCursor() {
    }

    public static String encode(Instant lastBucketStart) {
        byte[] bytes = lastBucketStart.toString().getBytes(StandardCharsets.UTF_8);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static Optional<Instant> decode(String cursor) {
        try {
            String text = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            return Optional.of(Instant.parse(text));
        } catch (IllegalArgumentException | DateTimeException e) {
            return Optional.empty();
        }
    }
}
