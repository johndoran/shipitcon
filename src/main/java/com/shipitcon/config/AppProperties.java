package com.shipitcon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Everything under {@code app.}.
 *
 * @param people        Google accounts allowed in, comma-separated emails ({@code SHIPITCON_PEOPLE})
 * @param localUsers    local only: usernames that sign in with {@code localPassword} ({@code LOCAL_USERS})
 * @param localPassword local only: their shared password ({@code LOCAL_PASSWORD})
 */
@ConfigurationProperties("app")
public record AppProperties(String people, String localUsers, String localPassword) {
}
