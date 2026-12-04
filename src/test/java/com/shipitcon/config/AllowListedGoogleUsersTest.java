package com.shipitcon.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AllowListedGoogleUsersTest {

    private static OidcUser google(String email, Boolean verified) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", "123");
        claims.put("email", email);
        if (verified != null) {
            claims.put("email_verified", verified);
        }
        OidcIdToken token = new OidcIdToken("token", Instant.now(), Instant.now().plusSeconds(60), claims);
        return new DefaultOidcUser(List.of(), token);
    }

    private static AllowListedGoogleUsers service(OidcUser fromGoogle) {
        return new AllowListedGoogleUsers(request -> fromGoogle, new PeopleAllowList("john@example.com"));
    }

    @Test
    void aVerifiedEmailOnTheListGetsIn() {
        OidcUser john = google("John@Example.com", true);

        assertThat(service(john).loadUser(null)).isSameAs(john);
    }

    @Test
    void anEmailNotOnTheListIsTurnedAway() {
        assertThatThrownBy(() -> service(google("someone@example.com", true)).loadUser((OidcUserRequest) null))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .satisfies(e -> assertThat(((OAuth2AuthenticationException) e).getError().getErrorCode())
                        .isEqualTo(AllowListedGoogleUsers.NOT_ON_THE_LIST));
    }

    @Test
    void anUnverifiedEmailIsTurnedAwayEvenWhenItsOnTheList() {
        assertThatThrownBy(() -> service(google("john@example.com", false)).loadUser(null))
                .isInstanceOf(OAuth2AuthenticationException.class);
        assertThatThrownBy(() -> service(google("john@example.com", null)).loadUser(null))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }
}
