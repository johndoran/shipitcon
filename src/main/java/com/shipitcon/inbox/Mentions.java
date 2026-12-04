package com.shipitcon.inbox;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds @username tags in notes. Pure.
 * <ul>
 * <li>A tag is @ then 2–50 of a–z, 0–9, dot, dash, underscore (the username rule), any case, read lower-cased.</li>
 * <li>Not after a letter, digit, dot or @, so an email address (tom@example.com) is never a tag.</li>
 * <li>Trailing dots are dropped, so "ask @tom." tags tom.</li>
 * <li>Only {@link #added} counts for telling people: re-saving notes that already tagged someone doesn't tell them again.</li>
 * </ul>
 */
public final class Mentions {

    private static final Pattern TAG = Pattern.compile("(?<![\\p{Alnum}.@])@([A-Za-z0-9._-]{2,50})");

    private Mentions() {
    }

    /** Every username tagged, in the order first tagged. Says nothing about whether they exist. */
    public static Set<String> in(String text) {
        Set<String> found = new LinkedHashSet<>();
        if (text == null) {
            return found;
        }
        Matcher m = TAG.matcher(text);
        while (m.find()) {
            String name = m.group(1).toLowerCase(Locale.ROOT).replaceAll("\\.+$", "");
            if (name.length() >= 2) {
                found.add(name);
            }
        }
        return found;
    }

    /** Tagged in {@code after} but not in {@code before}. */
    public static Set<String> added(String before, String after) {
        Set<String> now = in(after);
        now.removeAll(in(before));
        return now;
    }
}
