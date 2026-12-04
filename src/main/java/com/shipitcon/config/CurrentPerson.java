package com.shipitcon.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** {@code personName} on every page: the Google first name, else the local username. */
@ControllerAdvice
public class CurrentPerson {

    @ModelAttribute("personName")
    public String personName(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        if (authentication.getPrincipal() instanceof OidcUser user) {
            return user.getGivenName() != null ? user.getGivenName() : user.getEmail();
        }
        return authentication.getName();
    }
}
