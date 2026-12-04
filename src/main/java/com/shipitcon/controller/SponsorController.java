package com.shipitcon.controller;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.service.BenefitSummary;
import com.shipitcon.service.EventStatusService;
import com.shipitcon.service.PackageCatalogue;
import com.shipitcon.service.SponsorPackages;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Sponsors: packages, money promised and paid, the merch they're bringing, and the benefits they're owed. */
@Controller
@RequestMapping("/events/{eventId}/sponsors")
public class SponsorController extends ScopedCrudController<Sponsor> {

    private final EventStatusService status;
    private final SponsorBenefitRepository benefits;
    private final Clock clock;
    private final PackageCatalogue packages;

    public SponsorController(Events events, SponsorRepository repository, EventStatusService status,
                             SponsorBenefitRepository benefits, Clock clock, PackageCatalogue packages) {
        super(events, "sponsors", repository, Sort.by("tier", "name"), Sponsor::new);
        this.status = status;
        this.benefits = benefits;
        this.clock = clock;
        this.packages = packages;
    }

    /** Richest tier first (the enum's order, not alphabetical), then by name. */
    @Override
    protected List<Sponsor> list(Event event) {
        return super.list(event).stream()
                .sorted(Comparator.comparing(Sponsor::getTier).thenComparing(Sponsor::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    protected void addListData(Event event, List<Sponsor> items, Model model) {
        model.addAttribute("summary", status.budget(event));
        model.addAttribute("merchMissing", items.stream()
                .filter(s -> s.getStatus().committed() && (s.getMerch() == null || s.getMerch().isBlank())).count());
        model.addAttribute("benefits", BenefitSummary.of(
                benefits.findByEventId(event.getId(), Sort.unsorted()), LocalDate.now(clock)));
        model.addAttribute("tiers", SponsorTier.values());
        SponsorPackages current = packages.current();
        model.addAttribute("packageTable", current.table());
        model.addAttribute("namedTable", current.namedTable());
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("tiers", SponsorTier.values());
        model.addAttribute("statuses", SponsorStatus.values());
        model.addAttribute("namedSponsorships", NamedSponsorship.values());
        if (model.getAttribute("item") instanceof Sponsor sponsor && sponsor.getId() != null) {
            model.addAttribute("sponsorBenefits", benefits.findBySponsorIdOrderByDueOnAscIdAsc(sponsor.getId()));
            model.addAttribute("standardPackage", packages.current().packageFor(sponsor));
            model.addAttribute("today", LocalDate.now(clock));
        }
    }

    /** Adds the standard package for the sponsor's level and named sponsorship, skipping what they already have. */
    @PostMapping("/{id}/package")
    public String addPackage(@ModelAttribute(name = "event", binding = false) Event event,
                             @ModelAttribute(name = "item", binding = false) Sponsor sponsor, RedirectAttributes redirect) {
        sponsor.setEvent(event); // the same row, already loaded: the sponsor's own is a lazy proxy outside a transaction
        List<SponsorBenefit> missing = packages.current().missing(sponsor,
                benefits.findBySponsorIdOrderByDueOnAscIdAsc(sponsor.getId()));
        benefits.saveAll(missing);
        redirect.addFlashAttribute("flash", missing.isEmpty()
                ? sponsor.getName() + " already has everything in their package."
                : "Added " + missing.size() + " benefits from their package.");
        return "redirect:/events/" + event.getId() + "/sponsors/" + sponsor.getId();
    }
}
