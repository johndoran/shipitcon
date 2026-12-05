package com.shipitcon.inbox;

import com.shipitcon.service.Timeline;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * One person's reminder email: across the events they're working on, what of theirs is late, and what's due in the
 * next {@link #DAYS_AHEAD} days. Built from the Timeline (already narrowed to their things), so "late" and "done" mean
 * what they mean there. The event's own days and the dinner aren't reminders. Nothing to say: no email. Pure.
 */
public final class Reminders {

    public static final int DAYS_AHEAD = 7;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.UK);

    /** One event's part: its name, its id (for links) and the entries to mention. */
    public record ForEvent(String eventName, long eventId, List<Timeline.Entry> entries) {
    }

    private Reminders() {
    }

    /** Not done, not a fixed date, and late or due within {@link #DAYS_AHEAD} days; late first, then by date. */
    public static List<Timeline.Entry> pick(List<Timeline.Entry> entries, LocalDate today) {
        LocalDate horizon = today.plusDays(DAYS_AHEAD);
        return entries.stream()
                .filter(e -> !e.kind().isFixed() && !e.done() && !e.date().isAfter(horizon))
                .sorted((a, b) -> a.late() != b.late() ? (a.late() ? -1 : 1) : a.date().compareTo(b.date()))
                .toList();
    }

    public static String subject(List<ForEvent> events) {
        long late = events.stream().flatMap(e -> e.entries().stream()).filter(Timeline.Entry::late).count();
        long total = events.stream().mapToLong(e -> e.entries().size()).sum();
        long soon = total - late;
        List<String> parts = new ArrayList<>();
        if (late > 0) {
            parts.add(late + " late");
        }
        if (soon > 0) {
            parts.add(soon + " due this week");
        }
        return "ShipItCon: " + String.join(", ", parts);
    }

    /**
     * @param name what to call them ("Hi Tom,")
     * @param link a full link for an event-relative path, or null when the app's address isn't known
     */
    public static String body(String name, List<ForEvent> events, LocalDate today, Function<String, String> link) {
        StringBuilder out = new StringBuilder("Hi ").append(name).append(",\n\nHere's what you're on for ShipItCon.\n");
        for (ForEvent e : events) {
            out.append("\n").append(e.eventName()).append("\n");
            for (Timeline.Entry entry : e.entries()) {
                out.append("- ").append(entry.late() ? "LATE, was due " : "Due ").append(DAY.format(entry.date()));
                if (entry.date().equals(today)) {
                    out.append(" (today)");
                }
                out.append(": ").append(entry.title()).append("\n");
                String url = link.apply("/events/" + e.eventId() + "/" + entry.path());
                if (url != null) {
                    out.append("  ").append(url).append("\n");
                }
            }
        }
        String all = link.apply("/");
        out.append("\nTick things off in ShipItCon HQ").append(all == null ? "." : ": " + all).append("\n");
        return out.toString();
    }
}
