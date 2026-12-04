package com.shipitcon.service;

import com.shipitcon.domain.LessonStatus;
import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Lesson;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.SwagItem;
import com.shipitcon.entity.Task;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The dashboard: how one edition stands today. Pure — built from rows already loaded.
 * <ul>
 * <li>Overdue: not done and due before today. Due soon: not done, due today or in the next {@link #DUE_SOON_DAYS} days.</li>
 * <li>Speakers in the pipeline: invited, submitted or shortlisted — not ideas, not declined.</li>
 * <li>Thank-yous owed: confirmed speakers not yet thanked, counted only once the event has started.</li>
 * <li>Badges to write: people whose badge wasn't printed (they registered after the print run).</li>
 * </ul>
 */
public record EventStatus(
        long daysToGo,
        long tasksOpen,
        List<Task> overdue,
        List<Task> dueSoon,
        long speakersConfirmed,
        Integer speakerTarget,
        long speakersInPipeline,
        long travelOutstanding,
        long thankYousOwed,
        BudgetSummary budget,
        long attendees,
        Integer capacity,
        long badgesToWrite,
        Map<String, Long> tshirtSizes,
        long scheduleProblems,
        long swagLow,
        long openLessons) {

    public static final int DUE_SOON_DAYS = 14;

    /** For the page's "Due in the next 14 days" heading. */
    public int dueSoonDays() {
        return DUE_SOON_DAYS;
    }

    public static EventStatus of(Event event, LocalDate today, Collection<Task> tasks, Collection<Speaker> speakers,
                                 Collection<Attendee> attendees, BudgetSummary budget, int scheduleProblems,
                                 Collection<SwagItem> swag, Collection<Lesson> lessons) {
        Comparator<Task> byDue = Comparator.comparing(Task::getDueOn);
        List<Task> open = tasks.stream().filter(t -> !t.isDone()).toList();
        List<Task> overdue = open.stream().filter(t -> t.isOverdue(today)).sorted(byDue).toList();
        LocalDate soon = today.plusDays(DUE_SOON_DAYS);
        List<Task> dueSoon = open.stream()
                .filter(t -> t.getDueOn() != null && !t.getDueOn().isBefore(today) && !t.getDueOn().isAfter(soon))
                .sorted(byDue)
                .toList();
        boolean started = !today.isBefore(event.getStartsOn());
        Map<String, Long> sizes = new TreeMap<>();
        attendees.stream()
                .map(Attendee::getTshirtSize)
                .filter(s -> s != null && !s.isBlank())
                .forEach(s -> sizes.merge(s.trim().toUpperCase(Locale.ROOT), 1L, Long::sum));
        return new EventStatus(
                ChronoUnit.DAYS.between(today, event.getStartsOn()),
                open.size(),
                overdue,
                dueSoon,
                speakers.stream().filter(Speaker::isConfirmed).count(),
                event.getSpeakerTarget(),
                speakers.stream().filter(s -> s.getStatus() == SpeakerStatus.INVITED
                        || s.getStatus() == SpeakerStatus.SUBMITTED || s.getStatus() == SpeakerStatus.SHORTLISTED).count(),
                speakers.stream().filter(Speaker::isTravelOutstanding).count(),
                started ? speakers.stream().filter(s -> s.isConfirmed() && !s.isThankYouSent()).count() : 0,
                budget,
                attendees.size(),
                event.getCapacity(),
                attendees.stream().filter(a -> !a.isBadgePrinted()).count(),
                sizes,
                scheduleProblems,
                swag.stream().filter(SwagItem::isLow).count(),
                lessons.stream().filter(l -> l.getStatus() == LessonStatus.OPEN).count());
    }
}
