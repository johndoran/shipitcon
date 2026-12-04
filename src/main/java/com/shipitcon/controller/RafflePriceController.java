package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.RafflePrice;
import com.shipitcon.repository.RafflePriceRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

/** The raffle's prices for one event, edited from the Raffle page, which lists them. */
@Controller
@RequestMapping("/events/{eventId}/raffle/prices")
public class RafflePriceController extends ScopedCrudController<RafflePrice> {

    public RafflePriceController(Events events, RafflePriceRepository repository) {
        super(events, "raffleprices", repository, Sort.by("lines"), RafflePrice::new);
    }

    /** The prices are listed on the Raffle page. */
    @Override
    public String list(@ModelAttribute(name = "event", binding = false) Event event, Model model) {
        return redirectToList(event);
    }

    @Override
    protected String redirectToList(Event event) {
        return "redirect:/events/" + event.getId() + "/raffle";
    }
}
