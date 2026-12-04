package com.shipitcon.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

/**
 * Sign in with Google, present only when GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET are both set.
 * Without them nobody can sign in with Google; locally, LOCAL_USERS sign in with a password instead.
 */
@Configuration
@Conditional(GoogleSignInConfig.Configured.class)
public class GoogleSignInConfig {

    public static final String REGISTRATION = "google";
    public static final String CALLBACK_PATH = "/login/oauth2/code/" + REGISTRATION;

    /**
     * With APP_BASE_URL set, Google always sends people back to the public address, whichever host
     * they started on; that's the one address to register with Google.
     */
    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @Value("${app.google.client-id}") String clientId, @Value("${app.google.client-secret}") String secret,
            @Value("${app.base-url:}") String baseUrl) {
        ClientRegistration google = CommonOAuth2Provider.GOOGLE.getBuilder(REGISTRATION)
                .clientId(clientId.trim())
                .clientSecret(secret.trim())
                .scope("openid", "email", "profile")
                .redirectUri(baseUrl.isBlank() ? "{baseUrl}" + CALLBACK_PATH : baseUrl.replaceAll("/+$", "") + CALLBACK_PATH)
                .build();
        return new InMemoryClientRegistrationRepository(google);
    }

    static class Configured implements Condition {
        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            var env = context.getEnvironment();
            return !env.getProperty("app.google.client-id", "").isBlank()
                    && !env.getProperty("app.google.client-secret", "").isBlank();
        }
    }
}
