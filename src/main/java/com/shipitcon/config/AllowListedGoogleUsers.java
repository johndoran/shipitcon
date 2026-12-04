package com.shipitcon.config;

import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/**
 * Lets a Google sign-in through only when Google has verified the email and it's on the allow-list.
 * Anyone else is sent back to sign-in with {@code ?denied}.
 */
public class AllowListedGoogleUsers implements OAuth2UserService<OidcUserRequest, OidcUser> {

    public static final String NOT_ON_THE_LIST = "not_on_the_list";

    private final OAuth2UserService<OidcUserRequest, OidcUser> google;
    private final PeopleAllowList people;

    public AllowListedGoogleUsers(OAuth2UserService<OidcUserRequest, OidcUser> google, PeopleAllowList people) {
        this.google = google;
        this.people = people;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest request) {
        OidcUser user = google.loadUser(request);
        if (!Boolean.TRUE.equals(user.getEmailVerified()) || !people.allows(user.getEmail())) {
            throw new OAuth2AuthenticationException(new OAuth2Error(NOT_ON_THE_LIST));
        }
        return user;
    }
}
