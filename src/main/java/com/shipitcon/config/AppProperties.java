package com.shipitcon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Everything under {@code app.}.
 *
 * @param adminUsername the first organiser's username, used only while there are none ({@code ADMIN_USERNAME})
 * @param adminPassword their password ({@code ADMIN_PASSWORD})
 * @param adminEmail    their email, optional ({@code ADMIN_EMAIL})
 * @param baseUrl       the app's address, for links in emails ({@code APP_URL}, e.g. https://shipitcon.herokuapp.com)
 * @param mailFrom      who emails come from ({@code MAIL_FROM}); no email is sent without it
 */
@ConfigurationProperties("app")
public record AppProperties(String adminUsername, String adminPassword, String adminEmail, String baseUrl, String mailFrom) {
}
