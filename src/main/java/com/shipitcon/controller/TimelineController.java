package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.repository.PartnerRepository;
import com.shipitcon.repository.RafflePrizeRepository;
import com.shipitcon.repository.SpeakerDinnerRepository;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.Timeline;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;

/** {@code /events/{id}/timeline}: everything dated on the event, month by month. {@code ?show=all} keeps done things in. */
@Controller
public class TimelineController {

    private final Events events;
    private final TaskRepository tasks;
    private final PartnerRepository partners;
    private final RafflePrizeRepository prizes;
    private final SpeakerDinnerRepository dinners;
    private final SponsorBenefitRepository benefits;
    private final Clock clock;

    public TimelineController(Events events, TaskRepository tasks, PartnerRepository partners, RafflePrizeRepository prizes,
                              SpeakerDinnerRepository dinners, SponsorBenefitRepository benefits, Clock clock) {
        this.dinners = dinners;
        this.benefits = benefits;
        this.events = events;
        this.tasks = tasks;
        this.partners = partners;
        this.prizes = prizes;
        this.clock = clock;
    }

    @GetMapping("/events/{eventId}/timeline")
    @Transactional(readOnly = true)
    public String timeline(@PathVariable long eventId, @RequestParam(required = false) String show, Model model) {
        Event event = events.get(eventId);
        LocalDate today = LocalDate.now(clock);
        boolean all = "all".equals(show);
        Timeline timeline = Timeline.of(event, today,
                tasks.findByEventId(eventId, Sort.unsorted()),
                partners.findByEventId(eventId, Sort.unsorted()),
                prizes.findByEventId(eventId, Sort.unsorted()),
                dinners.findByEventId(eventId).orElse(null),
                benefits.findByEventId(eventId, Sort.unsorted()));
        model.addAttribute("event", event);
        model.addAttribute("module", "timeline");
        model.addAttribute("timeline", timeline);
        model.addAttribute("months", timeline.months(today, !all));
        model.addAttribute("showAll", all);
        model.addAttribute("today", today);
        return "timeline/show";
    }
}
