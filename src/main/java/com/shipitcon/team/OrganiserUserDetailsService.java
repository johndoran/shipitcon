package com.shipitcon.team;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sign-in looks the username up lower-cased, as it was stored. */
@Service
public class OrganiserUserDetailsService implements UserDetailsService {

    private final OrganiserRepository repository;

    public OrganiserUserDetailsService(OrganiserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return repository.findByUsername(TeamRules.normaliseUsername(username))
                .map(OrganiserPrincipal::new)
                .orElseThrow(() -> new UsernameNotFoundException("No such organiser"));
    }
}
