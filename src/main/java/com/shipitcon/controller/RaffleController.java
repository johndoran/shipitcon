package com.shipitcon.controller;

import com.shipitcon.domain.PrizeStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.RafflePrize;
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

/** Raffle prizes: who we've asked, what's promised, what's in hand, and who won. */
@Controller
@RequestMapping("/events/{eventId}/raffle")
public class RaffleController extends ScopedCrudController<RafflePrize> {

    private final PartnerRepository partners;
    private final Clock clock;

    public RaffleController(Events events, RafflePrizeRepository repository, PartnerRepository partners, Clock clock) {
        super(events, "raffle", repository, Sort.by("status", "prize"), RafflePrize::new);
        this.partners = partners;
        this.clock = clock;
    }

    @Override
    protected void addListData(Event event, List<RafflePrize> items, Model model) {
        model.addAttribute("outreach", Outreach.of(partners.findByEventId(event.getId(), Sort.unsorted()), items, LocalDate.now(clock)));
        model.addAttribute("today", LocalDate.now(clock));
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("statuses", PrizeStatus.values());
    }
}
