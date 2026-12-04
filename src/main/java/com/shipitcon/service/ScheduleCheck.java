package com.shipitcon.service;

import com.shipitcon.domain.SlotKind;
import com.shipitcon.entity.ScheduleSlot;
import com.shipitcon.entity.Speaker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * What's wrong with a schedule: a slot that ends before it starts, two slots in one room at once,
 * a speaker in two places at once, and a talk given by someone who hasn't confirmed.
 * A blank room is the main stage. Slots that only touch (one ends at 10:30, the next starts at 10:30) are fine.
 */
public final class ScheduleCheck {

    public static final String MAIN_STAGE = "Main stage";

    public record Problem(Long slotId, String message) {
    }

    private static final Set<SlotKind> SPOKEN = Set.of(SlotKind.TALK, SlotKind.KEYNOTE, SlotKind.PANEL);

    private ScheduleCheck() {
    }

    public static List<Problem> check(List<ScheduleSlot> slots) {
        List<ScheduleSlot> ordered = slots.stream()
                .sorted(Comparator.comparing(ScheduleSlot::getDate).thenComparing(ScheduleSlot::getStartsAt)
                        .thenComparing(ScheduleSlot::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<Problem> problems = new ArrayList<>();
        for (int i = 0; i < ordered.size(); i++) {
            ScheduleSlot slot = ordered.get(i);
            if (!slot.getEndsAt().isAfter(slot.getStartsAt())) {
                problems.add(new Problem(slot.getId(), "Ends before it starts."));
                continue;
            }
            Speaker speaker = slot.getSpeaker();
            if (speaker != null && SPOKEN.contains(slot.getKind()) && !speaker.isConfirmed()) {
                problems.add(new Problem(slot.getId(), speaker.getName() + " isn't confirmed yet."));
            }
            for (int j = 0; j < i; j++) {
                ScheduleSlot earlier = ordered.get(j);
                if (!overlap(earlier, slot)) {
                    continue;
                }
                if (room(earlier).equals(room(slot))) {
                    problems.add(new Problem(slot.getId(),
                            "Clashes with “" + earlier.getTitle() + "” in " + displayRoom(slot) + "."));
                }
                if (speaker != null && earlier.getSpeaker() != null
                        && Objects.equals(speaker.getId(), earlier.getSpeaker().getId())) {
                    problems.add(new Problem(slot.getId(),
                            speaker.getName() + " is also in “" + earlier.getTitle() + "” at the same time."));
                }
            }
        }
        return problems;
    }

    public static String displayRoom(ScheduleSlot slot) {
        return slot.getRoom() == null || slot.getRoom().isBlank() ? MAIN_STAGE : slot.getRoom().trim();
    }

    static boolean overlap(ScheduleSlot a, ScheduleSlot b) {
        return a.getDate().equals(b.getDate())
                && a.getEndsAt().isAfter(a.getStartsAt())
                && a.getStartsAt().isBefore(b.getEndsAt())
                && b.getStartsAt().isBefore(a.getEndsAt());
    }

    private static String room(ScheduleSlot slot) {
        return displayRoom(slot).toLowerCase(Locale.ROOT);
    }
}
