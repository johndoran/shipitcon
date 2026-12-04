package com.shipitcon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Everything under {@code app.}.
 *
 * @param adminUsername the first organiser's username, used only while there are none ({@code ADMIN_USERNAME})
 * @param adminPassword their password ({@code ADMIN_PASSWORD})
 */
@ConfigurationProperties("app")
public record AppProperties(String adminUsername, String adminPassword) {
}
