package com.shipitcon.controller;

import com.shipitcon.domain.BenefitStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.service.BenefitSummary;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Every sponsor benefit on one event, sponsor by sponsor, until each is delivered. */
@Controller
@RequestMapping("/events/{eventId}/benefits")
public class SponsorBenefitController extends ScopedCrudController<SponsorBenefit> {

    private final SponsorRepository sponsors;
    private final Clock clock;

    public SponsorBenefitController(Events events, SponsorBenefitRepository repository, SponsorRepository sponsors, Clock clock) {
        super(events, "benefits", repository, Sort.unsorted(), SponsorBenefit::new);
        this.sponsors = sponsors;
        this.clock = clock;
    }

    /** By sponsor (richest tier first), then due date, undated last. */
    @Override
    protected List<SponsorBenefit> list(Event event) {
        return super.list(event).stream()
                .sorted(Comparator.comparing((SponsorBenefit b) -> b.getSponsor().getTier())
                        .thenComparing(b -> b.getSponsor().getName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(SponsorBenefit::getDueOn, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SponsorBenefit::getId))
                .toList();
    }

    @Override
    protected void addListData(Event event, List<SponsorBenefit> items, Model model) {
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("today", today);
        model.addAttribute("benefits", BenefitSummary.of(items, today));
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("statuses", BenefitStatus.values());
        model.addAttribute("sponsors", sponsors.findByEventId(event.getId(), Sort.by("tier", "name")));
    }

    /** The sponsor comes as {@code sponsorId}: one of this event's sponsors, and a benefit needs one. */
    @Override
    protected void prepare(Event event, SponsorBenefit item, Map<String, String> params, BindingResult result) {
        String id = params.get("sponsorId");
        Sponsor sponsor = null;
        if (id != null && !id.isBlank()) {
            try {
                sponsor = sponsors.findByIdAndEventId(Long.parseLong(id.trim()), event.getId()).orElse(null);
            } catch (NumberFormatException e) {
                sponsor = null;
            }
        } else if (id == null) {
            sponsor = item.getSponsor();
        }
        if (sponsor == null) {
            result.rejectValue("sponsor", "sponsor.unknown", "Pick one of this event's sponsors.");
        } else {
            item.setSponsor(sponsor);
        }
    }

    /** Ticks a benefit delivered (or back to to-do) from the list. */
    @PostMapping("/{id}/toggle")
    public String toggle(@ModelAttribute(name = "event", binding = false) Event event,
                         @ModelAttribute(name = "item", binding = false) SponsorBenefit benefit) {
        benefit.setStatus(benefit.getStatus() == BenefitStatus.DELIVERED ? BenefitStatus.TO_DO : BenefitStatus.DELIVERED);
        repository.save(benefit);
        return redirectToList(event);
    }
}
