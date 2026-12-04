package com.shipitcon.config;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Who may sign in with Google: the emails in {@code SHIPITCON_PEOPLE}, compared trimmed and lower-cased.
 * Empty means nobody, never everybody: this app holds budgets, contracts and people's phone numbers.
 */
public final class PeopleAllowList {

    private final Set<String> emails;

    public PeopleAllowList(String commaSeparated) {
        this.emails = commaSeparated == null ? Set.of() : Arrays.stream(commaSeparated.split(","))
                .map(PeopleAllowList::normalise)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    public boolean allows(String email) {
        return email != null && emails.contains(normalise(email));
    }

    public boolean isEmpty() {
        return emails.isEmpty();
    }

    public int size() {
        return emails.size();
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
