package com.shipitcon.team;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * What a username and password have to be. Pure, so the rules are tested on their own.
 * <ul>
 * <li>Usernames are lower-cased and trimmed, then 2–50 of a–z, 0–9, dot, dash, underscore.
 * Sign-in lower-cases what's typed the same way, so "John" and "john" are one person.</li>
 * <li>Passwords are at least {@link #MIN_PASSWORD} characters. No other rules: length is what matters.</li>
 * <li>An email is optional. When given it's trimmed and must look like one address: something@something.tld, no
 * spaces, at most 254 characters. Case is kept.</li>
 * </ul>
 */
public final class TeamRules {

    public static final int MIN_PASSWORD = 10;
    public static final int MAX_PASSWORD = 200;
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9._-]{2,50}");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@,;<>]+@[^\\s@,;<>]+\\.[^\\s@,;<>.]+");

    private TeamRules() {
    }

    public static String normaliseUsername(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    /** Why the username can't be used, or empty if it can (before checking it's free). */
    public static Optional<String> usernameProblem(String raw) {
        return USERNAME.matcher(normaliseUsername(raw)).matches()
                ? Optional.empty()
                : Optional.of("Use 2–50 letters, numbers, dots, dashes or underscores.");
    }

    public static Optional<String> passwordProblem(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            return Optional.of("At least " + MIN_PASSWORD + " characters.");
        }
        if (password.length() > MAX_PASSWORD) {
            return Optional.of("At most " + MAX_PASSWORD + " characters.");
        }
        return Optional.empty();
    }

    /** The email to store: trimmed, or null when blank. */
    public static String normaliseEmail(String raw) {
        return raw == null || raw.isBlank() ? null : raw.trim();
    }

    /** Why the email can't be used, or empty if it can (blank is fine: no email). */
    public static Optional<String> emailProblem(String raw) {
        String email = normaliseEmail(raw);
        if (email == null) {
            return Optional.empty();
        }
        return email.length() <= 254 && EMAIL.matcher(email).matches()
                ? Optional.empty()
                : Optional.of("That doesn't look like an email address.");
    }
}
