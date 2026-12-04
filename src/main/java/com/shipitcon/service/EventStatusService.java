package com.shipitcon.service;

import com.shipitcon.entity.Event;
import com.shipitcon.repository.AttendeeRepository;
import com.shipitcon.repository.BudgetLineRepository;
import com.shipitcon.repository.DinnerGuestRepository;
import com.shipitcon.repository.LessonRepository;
import com.shipitcon.repository.PartnerRepository;
import com.shipitcon.repository.RafflePrizeRepository;
import com.shipitcon.repository.ScheduleSlotRepository;
import com.shipitcon.repository.SpeakerDinnerRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.repository.SwagItemRepository;
import com.shipitcon.repository.TaskRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

/** Loads one edition's rows and hands them to the pure {@link EventStatus} and {@link BudgetSummary}. */
@Service
public class EventStatusService {

    private final TaskRepository tasks;
    private final SpeakerRepository speakers;
    private final AttendeeRepository attendees;
    private final BudgetLineRepository budget;
    private final SponsorRepository sponsors;
    private final ScheduleSlotRepository slots;
    private final SwagItemRepository swag;
    private final LessonRepository lessons;
    private final PartnerRepository partners;
    private final RafflePrizeRepository prizes;
    private final SpeakerDinnerRepository dinners;
    private final DinnerGuestRepository guests;
    private final SponsorBenefitRepository benefits;
    private final Clock clock;

    public EventStatusService(TaskRepository tasks, SpeakerRepository speakers, AttendeeRepository attendees,
                              BudgetLineRepository budget, SponsorRepository sponsors, ScheduleSlotRepository slots,
                              SwagItemRepository swag, LessonRepository lessons, PartnerRepository partners,
                              RafflePrizeRepository prizes, SpeakerDinnerRepository dinners, DinnerGuestRepository guests,
                              SponsorBenefitRepository benefits, Clock clock) {
        this.benefits = benefits;
        this.dinners = dinners;
        this.guests = guests;
        this.tasks = tasks;
        this.speakers = speakers;
        this.attendees = attendees;
        this.budget = budget;
        this.sponsors = sponsors;
        this.slots = slots;
        this.swag = swag;
        this.lessons = lessons;
        this.partners = partners;
        this.prizes = prizes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public BudgetSummary budget(Event event) {
        return BudgetSummary.of(budget.findByEventId(event.getId(), Sort.unsorted()),
                sponsors.findByEventId(event.getId(), Sort.unsorted()),
                attendees.findByEventId(event.getId(), Sort.unsorted()),
                event.getTicketPrice());
    }

    @Transactional(readOnly = true)
    public Outreach outreach(Event event) {
        return Outreach.of(partners.findByEventId(event.getId(), Sort.unsorted()),
                prizes.findByEventId(event.getId(), Sort.unsorted()), LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public BenefitSummary benefits(Event event) {
        return BenefitSummary.of(benefits.findByEventId(event.getId(), Sort.unsorted()), LocalDate.now(clock));
    }

    @Transactional(readOnly = true)
    public DinnerSummary dinner(Event event) {
        return DinnerSummary.of(dinners.findByEventId(event.getId()).orElse(null),
                guests.findByEventId(event.getId(), Sort.unsorted()),
                speakers.findByEventId(event.getId(), Sort.unsorted()));
    }

    @Transactional(readOnly = true)
    public EventStatus status(Event event) {
        Long id = event.getId();
        return EventStatus.of(event, LocalDate.now(clock),
                tasks.findByEventId(id, Sort.unsorted()),
                speakers.findByEventId(id, Sort.unsorted()),
                attendees.findByEventId(id, Sort.unsorted()),
                budget(event),
                ScheduleCheck.check(slots.findByEventId(id, Sort.unsorted())).size(),
                swag.findAll(),
                lessons.findAll());
    }
}
