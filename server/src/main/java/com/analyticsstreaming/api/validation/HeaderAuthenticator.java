package com.analyticsstreaming.api.validation;

import com.analyticsstreaming.api.error.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Step 1 of every API: reads the user ID from the X-User-Id header.
 * Demo only: the header is trusted as sent. In production this becomes a signed-token check
 * (for example a Cognito JWT) whose subject is the user ID; nothing after this step changes.
 */
@Component
public class HeaderAuthenticator {

    public static final String HEADER = "X-User-Id";
    private static final Logger LOG = LoggerFactory.getLogger(HeaderAuthenticator.class);

    public String authenticate(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw ApiException.unauthenticated("An " + HEADER + " header is required.");
        }
        String userId = userIdHeader.strip();
        LOG.debug("Authenticated user {}", userId);
        return userId;
    }
}
