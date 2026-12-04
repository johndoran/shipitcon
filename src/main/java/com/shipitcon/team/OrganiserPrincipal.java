package com.shipitcon.team;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** The signed-in organiser: Spring's user plus the name the header shows. */
public class OrganiserPrincipal extends User {

    private final String displayName;

    public OrganiserPrincipal(Organiser organiser) {
        super(organiser.getUsername(), organiser.getPasswordHash(), AuthorityUtils.createAuthorityList("ROLE_ORGANISER"));
        this.displayName = organiser.getDisplayName();
    }

    public String getDisplayName() {
        return displayName;
    }
}
