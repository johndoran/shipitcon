package com.shipitcon.team;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Adding organisers, setting passwords and removing people. Any organiser can do all of it: there are
 * three of us, and the alternative is a role system nobody needs. Each method returns the problem to show,
 * or empty when it worked.
 */
@Service
public class Team {

    private final OrganiserRepository repository;
    private final PasswordEncoder encoder;

    public Team(OrganiserRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    public List<Organiser> everyone() {
        return repository.findAllByOrderByDisplayNameAsc();
    }

    public boolean isEmpty() {
        return repository.count() == 0;
    }

    @Transactional
    public Optional<String> add(String username, String displayName, String password) {
        return add(username, displayName, password, null);
    }

    @Transactional
    public Optional<String> add(String username, String displayName, String password, String email) {
        Optional<String> problem = TeamRules.usernameProblem(username)
                .or(() -> TeamRules.passwordProblem(password))
                .or(() -> TeamRules.emailProblem(email));
        if (problem.isPresent()) {
            return problem;
        }
        String name = TeamRules.normaliseUsername(username);
        if (repository.existsByUsername(name)) {
            return Optional.of("Someone already has the username " + name + ".");
        }
        Organiser organiser = new Organiser();
        organiser.setUsername(name);
        organiser.setDisplayName(displayName == null || displayName.isBlank() ? name : displayName.trim());
        organiser.setPasswordHash(encoder.encode(password));
        organiser.setEmail(TeamRules.normaliseEmail(email));
        repository.save(organiser);
        return Optional.empty();
    }

    @Transactional
    public Optional<String> setPassword(long id, String password) {
        Optional<String> problem = TeamRules.passwordProblem(password);
        if (problem.isPresent()) {
            return problem;
        }
        Optional<Organiser> organiser = repository.findById(id);
        if (organiser.isEmpty()) {
            return Optional.of("That person has been removed.");
        }
        organiser.get().setPasswordHash(encoder.encode(password));
        return Optional.empty();
    }

    /** Sets (or, when blank, clears) where their reminders go. */
    @Transactional
    public Optional<String> setEmail(long id, String email) {
        Optional<String> problem = TeamRules.emailProblem(email);
        if (problem.isPresent()) {
            return problem;
        }
        Optional<Organiser> organiser = repository.findById(id);
        if (organiser.isEmpty()) {
            return Optional.of("That person has been removed.");
        }
        organiser.get().setEmail(TeamRules.normaliseEmail(email));
        return Optional.empty();
    }

    /** Never yourself, so there's always someone left who can sign in and add people back. */
    @Transactional
    public Optional<String> remove(long id, String signedInUsername) {
        Optional<Organiser> organiser = repository.findById(id);
        if (organiser.isEmpty()) {
            return Optional.empty();
        }
        if (organiser.get().getUsername().equals(signedInUsername)) {
            return Optional.of("You can't remove yourself.");
        }
        repository.delete(organiser.get());
        return Optional.empty();
    }
}
