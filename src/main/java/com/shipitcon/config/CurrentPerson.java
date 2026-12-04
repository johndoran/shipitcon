package com.shipitcon.config;

import com.shipitcon.inbox.Notifications;
import com.shipitcon.team.OrganiserPrincipal;
import com.shipitcon.team.OrganiserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** On every page: {@code personName}, the organiser's display name (else the username), and {@code inboxUnread}. */
@ControllerAdvice
public class CurrentPerson {

    private final OrganiserRepository organisers;
    private final Notifications notifications;

    public CurrentPerson(OrganiserRepository organisers, Notifications notifications) {
        this.organisers = organisers;
        this.notifications = notifications;
    }

    @ModelAttribute("inboxUnread")
    public long inboxUnread(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return 0;
        }
        return organisers.findByUsername(authentication.getName()).map(notifications::unread).orElse(0L);
    }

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
