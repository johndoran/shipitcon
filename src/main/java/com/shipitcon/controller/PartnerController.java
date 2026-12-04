package com.shipitcon.controller;

import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Partner;
import com.shipitcon.repository.PartnerRepository;
import com.shipitcon.repository.RafflePrizeRepository;
import com.shipitcon.service.Outreach;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Charities, community groups and media we're asking to take part, and what we raised for the charity. */
@Controller
@RequestMapping("/events/{eventId}/partners")
public class PartnerController extends ScopedCrudController<Partner> {

    private final RafflePrizeRepository prizes;
    private final Clock clock;

    public PartnerController(Events events, PartnerRepository repository, RafflePrizeRepository prizes, Clock clock) {
        super(events, "partners", repository, Sort.by("kind", "name"), Partner::new);
        this.prizes = prizes;
        this.clock = clock;
    }

    @Override
    protected void addListData(Event event, List<Partner> items, Model model) {
        model.addAttribute("outreach", Outreach.of(items, prizes.findByEventId(event.getId(), Sort.unsorted()), LocalDate.now(clock)));
        model.addAttribute("today", LocalDate.now(clock));
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("kinds", PartnerKind.values());
        model.addAttribute("statuses", OutreachStatus.values());
    }
}
