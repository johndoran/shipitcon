package com.shipitcon.config;

import com.shipitcon.team.OrganiserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** {@code personName} on every page: the organiser's display name, else the username. */
@ControllerAdvice
public class CurrentPerson {

    @ModelAttribute("personName")
    public String personName(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        if (authentication.getPrincipal() instanceof OrganiserPrincipal organiser) {
            return organiser.getDisplayName();
        }
        return authentication.getName();
    }
}
