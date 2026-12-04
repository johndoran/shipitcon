package com.shipitcon.controller;

import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.service.EventStatusService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/** Sponsors: packages, money promised and paid, and the merch they're bringing. */
@Controller
@RequestMapping("/events/{eventId}/sponsors")
public class SponsorController extends ScopedCrudController<Sponsor> {

    private final EventStatusService status;

    public SponsorController(Events events, SponsorRepository repository, EventStatusService status) {
        super(events, "sponsors", repository, Sort.by("tier", "name"), Sponsor::new);
        this.status = status;
    }

    @Override
    protected void addListData(Event event, List<Sponsor> items, Model model) {
        model.addAttribute("summary", status.budget(event));
        model.addAttribute("merchMissing", items.stream()
                .filter(s -> s.getStatus().committed() && (s.getMerch() == null || s.getMerch().isBlank())).count());
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("tiers", SponsorTier.values());
        model.addAttribute("statuses", SponsorStatus.values());
    }
}
