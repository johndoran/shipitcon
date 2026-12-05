package com.shipitcon.inbox;

import com.shipitcon.entity.Event;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.PartnerRepository;
import com.shipitcon.repository.RafflePrizeRepository;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.Timeline;
import com.shipitcon.service.Who;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.Team;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Weekday mornings (8am Dublin, {@code REMINDERS_CRON}): each organiser with an email gets one email of what's theirs
 * and late or due this week, across every event that hasn't finished more than {@link #AFTER_DAYS} days ago (the
 * run-up has steps after the day). Also on demand from the Team page.
 */
@Service
public class ReminderJob {

    private static final Logger log = LoggerFactory.getLogger(ReminderJob.class);
    static final int AFTER_DAYS = 30;

    private final Team team;
    private final EventRepository events;
    private final TaskRepository tasks;
    private final PartnerRepository partners;
    private final RafflePrizeRepository prizes;
    private final SponsorBenefitRepository benefits;
    private final Mailer mailer;
    private final Clock clock;

    public ReminderJob(Team team, EventRepository events, TaskRepository tasks, PartnerRepository partners,
                       RafflePrizeRepository prizes, SponsorBenefitRepository benefits,
                       Mailer mailer, Clock clock) {
        this.team = team;
        this.events = events;
        this.tasks = tasks;
        this.partners = partners;
        this.prizes = prizes;
        this.benefits = benefits;
        this.mailer = mailer;
        this.clock = clock;
    }

    @Scheduled(cron = "${app.reminders-cron:0 0 8 * * MON-FRI}", zone = "Europe/Dublin")
    public void weekdayMorning() {
        if (mailer.isReady()) {
            log.info("Sent {} reminder emails", sendAll());
        }
    }

    /** Emails everyone who has an email and something due; returns how many emails went out. */
    @Transactional(readOnly = true)
    public int sendAll() {
        LocalDate today = LocalDate.now(clock);
        List<Event> current = events.findAll().stream()
                .filter(e -> !(e.getEndsOn() != null ? e.getEndsOn() : e.getStartsOn()).plusDays(AFTER_DAYS).isBefore(today))
                .sorted((a, b) -> a.getStartsOn().compareTo(b.getStartsOn()))
                .toList();
        int sent = 0;
        for (Organiser person : team.everyone()) {
            if (person.getEmail() == null || person.getEmail().isBlank()) {
                continue;
            }
            List<Reminders.ForEvent> theirs = forPerson(person, current, today);
            if (!theirs.isEmpty() && mailer.send(person, Reminders.subject(theirs),
                    Reminders.body(person.getDisplayName(), theirs, today, mailer::link))) {
                sent++;
            }
        }
        return sent;
    }

    private List<Reminders.ForEvent> forPerson(Organiser person, List<Event> current, LocalDate today) {
        String who = person.getUsername();
        List<Reminders.ForEvent> out = new ArrayList<>();
        for (Event e : current) {
            long id = e.getId();
            Timeline timeline = Timeline.of(e, today,
                    Who.keep(tasks.findByEventId(id, Sort.unsorted()), who),
                    Who.keep(partners.findByEventId(id, Sort.unsorted()), who),
                    Who.keep(prizes.findByEventId(id, Sort.unsorted()), who),
                    null,
                    Who.keep(benefits.findByEventId(id, Sort.unsorted()), who));
            List<Timeline.Entry> picked = Reminders.pick(timeline.entries(), today);
            if (!picked.isEmpty()) {
                out.add(new Reminders.ForEvent(e.getName(), id, picked));
            }
        }
        return out;
    }
}
