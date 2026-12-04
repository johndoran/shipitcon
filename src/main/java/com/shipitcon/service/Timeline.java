package com.shipitcon.service;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.Partner;
import com.shipitcon.entity.RafflePrize;
import com.shipitcon.entity.Task;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything on one event that has a date, in date order: run-up tasks by their due date, partners and raffle
 * prizes by their follow-up date, and the event's own days. Pure.
 * <ul>
 * <li><b>Done</b>: a task marked done, a partner agreed or declined, a prize in hand or declined.</li>
 * <li><b>Late</b>: not done and dated before today. The event's own days are never late.</li>
 * <li>Things with no date aren't on it; {@link #undated} says how many, so they aren't forgotten.</li>
 * <li>Same day: the event first, then tasks, partners, prizes, each by title.</li>
 * </ul>
 */
public record Timeline(List<Entry> entries, long undated) {

    public enum Kind {
        EVENT("ShipItCon"), TASK("Run-up"), PARTNER("Partner"), PRIZE("Raffle");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /**
     * @param path  where it's edited, under the event ({@code tasks/12}), or blank for the event itself
     * @param area  the run-up area, or the kind of partner; for the label beside the title
     */
    public record Entry(LocalDate date, Kind kind, String title, String area, String owner, String path,
                        boolean done, boolean late) {
    }

    /**
     * One month's entries. In today's month, {@code todayAt} is where the page draws the "today" line: the index of
     * the first entry dated today or later ({@code entries.size()} when they're all earlier). Elsewhere it's -1.
     */
    public record Month(YearMonth month, List<Entry> entries, int todayAt) {
    }

    public static Timeline of(Event event, LocalDate today, Collection<Task> tasks, Collection<Partner> partners,
                              Collection<RafflePrize> prizes) {
        List<Entry> entries = new ArrayList<>();
        LocalDate last = event.getEndsOn() != null ? event.getEndsOn() : event.getStartsOn();
        boolean over = last.isBefore(today);
        entries.add(new Entry(event.getStartsOn(), Kind.EVENT,
                event.getEndsOn() != null && !event.getEndsOn().equals(event.getStartsOn())
                        ? event.getName() + " starts" : event.getName(),
                event.getCity(), null, "", over, false));
        if (event.getEndsOn() != null && event.getEndsOn().isAfter(event.getStartsOn())) {
            entries.add(new Entry(event.getEndsOn(), Kind.EVENT, event.getName() + " ends", event.getCity(), null, "", over, false));
        }
        long undated = 0;
        for (Task t : tasks) {
            if (t.getDueOn() == null) {
                undated++;
                continue;
            }
            entries.add(new Entry(t.getDueOn(), Kind.TASK, t.getTitle(), t.getArea().label(), t.getOwner(),
                    "tasks/" + t.getId(), t.isDone(), !t.isDone() && t.getDueOn().isBefore(today)));
        }
        for (Partner p : partners) {
            if (p.getFollowUpOn() == null) {
                undated++;
                continue;
            }
            entries.add(new Entry(p.getFollowUpOn(), Kind.PARTNER, "Follow up: " + p.getName() + " (" + p.getStatus().label() + ")",
                    p.getKind().label(), p.getOwner(), "partners/" + p.getId(), p.isSettled(),
                    !p.isSettled() && p.getFollowUpOn().isBefore(today)));
        }
        for (RafflePrize r : prizes) {
            if (r.getFollowUpOn() == null) {
                undated++;
                continue;
            }
            String from = r.getDonor() == null ? "" : " from " + r.getDonor();
            entries.add(new Entry(r.getFollowUpOn(), Kind.PRIZE, "Raffle prize: " + r.getPrize() + from + " (" + r.getStatus().label() + ")",
                    null, r.getOwner(), "raffle/" + r.getId(), r.isSettled(),
                    !r.isSettled() && r.getFollowUpOn().isBefore(today)));
        }
        entries.sort(Comparator.comparing(Entry::date).thenComparing(Entry::kind).thenComparing(Entry::title));
        return new Timeline(List.copyOf(entries), undated);
    }

    /** The entries by month, oldest first; done entries left out when {@code openOnly}. */
    public List<Month> months(LocalDate today, boolean openOnly) {
        Map<YearMonth, List<Entry>> byMonth = new LinkedHashMap<>();
        entries.stream()
                .filter(e -> !openOnly || !e.done() || e.kind() == Kind.EVENT)
                .forEach(e -> byMonth.computeIfAbsent(YearMonth.from(e.date()), m -> new ArrayList<>()).add(e));
        YearMonth now = YearMonth.from(today);
        return byMonth.entrySet().stream().map(m -> {
            int at = -1;
            if (m.getKey().equals(now)) {
                at = m.getValue().size();
                for (int i = 0; i < m.getValue().size(); i++) {
                    if (!m.getValue().get(i).date().isBefore(today)) {
                        at = i;
                        break;
                    }
                }
            }
            return new Month(m.getKey(), m.getValue(), at);
        }).toList();
    }

    public long late() {
        return entries.stream().filter(Entry::late).count();
    }

    public long open() {
        return entries.stream().filter(e -> !e.done() && e.kind() != Kind.EVENT).count();
    }
}
