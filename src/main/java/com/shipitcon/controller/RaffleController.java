package com.shipitcon.controller;

import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
import com.shipitcon.domain.PrizeStatus;
import com.shipitcon.entity.RafflePrice;
import com.shipitcon.repository.RafflePriceRepository;
import com.shipitcon.service.RafflePrices;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;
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
    private final RafflePriceRepository prices;
    private final Clock clock;

    public RaffleController(Events events, RafflePrizeRepository repository, PartnerRepository partners,
                            RafflePriceRepository prices, Clock clock) {
        super(events, "raffle", repository, Sort.by("status", "prize"), RafflePrize::new);
        this.partners = partners;
        this.prices = prices;
        this.clock = clock;
    }

    /** The 2026 prices: €10 a line, 3 lines for €20. */
    static final List<int[]> PRICES_2026 = List.of(new int[]{1, 10}, new int[]{3, 20});

    @Override
    protected void addListData(Event event, List<RafflePrize> items, Model model) {
        model.addAttribute("outreach", Outreach.of(partners.findByEventId(event.getId(), Sort.unsorted()), items, LocalDate.now(clock)));
        model.addAttribute("today", LocalDate.now(clock));
        List<RafflePrice> eventPrices = prices.findByEventId(event.getId(), Sort.by("lines"));
        model.addAttribute("prices", eventPrices);
        model.addAttribute("quotes", RafflePrices.table(eventPrices, 10));
        model.addAttribute("causes", partners.findByEventId(event.getId(), Sort.by("name")).stream()
                .filter(p -> p.getKind() == PartnerKind.CHARITY && p.getStatus() != OutreachStatus.DECLINED).toList());
    }

    /** Adds the 2026 prices this event doesn't have yet (matched by number of lines). */
    @PostMapping("/use-2026-prices")
    public String use2026Prices(@ModelAttribute(name = "event", binding = false) Event event, RedirectAttributes redirect) {
        Set<Integer> have = prices.findByEventId(event.getId(), Sort.unsorted()).stream()
                .map(RafflePrice::getLines).collect(Collectors.toSet());
        List<RafflePrice> adding = PRICES_2026.stream().filter(p -> !have.contains(p[0])).map(p -> {
            RafflePrice price = new RafflePrice();
            price.setEvent(event);
            price.setLines(p[0]);
            price.setPrice(BigDecimal.valueOf(p[1]));
            return price;
        }).toList();
        prices.saveAll(adding);
        redirect.addFlashAttribute("flash", adding.isEmpty() ? "You already have the 2026 prices." : "Added the 2026 prices.");
        return redirectToList(event);
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("statuses", PrizeStatus.values());
    }
}
