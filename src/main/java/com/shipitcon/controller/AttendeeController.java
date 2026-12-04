package com.shipitcon.controller;

import com.shipitcon.domain.TicketType;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.Event;
import com.shipitcon.repository.AttendeeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Registration: who's coming, badges printed or to write by hand, T-shirt sizes, check-in on the day. */
@Controller
@RequestMapping("/events/{eventId}/attendees")
public class AttendeeController extends ScopedCrudController<Attendee> {

    public AttendeeController(Events events, AttendeeRepository repository) {
        super(events, "attendees", repository, Sort.by("name"), Attendee::new);
    }

    @Override
    protected void addListData(Event event, List<Attendee> items, Model model) {
        Map<TicketType, Long> byType = new LinkedHashMap<>();
        Arrays.stream(TicketType.values()).forEach(t -> byType.put(t, items.stream().filter(a -> a.getTicketType() == t).count()));
        Map<String, Long> sizes = new TreeMap<>();
        items.stream().map(Attendee::getTshirtSize).filter(s -> s != null && !s.isBlank())
                .forEach(s -> sizes.merge(s.trim().toUpperCase(Locale.ROOT), 1L, Long::sum));
        model.addAttribute("byType", byType);
        model.addAttribute("sizes", sizes);
        model.addAttribute("badgesToWrite", items.stream().filter(a -> !a.isBadgePrinted()).count());
        model.addAttribute("checkedIn", items.stream().filter(Attendee::isCheckedIn).count());
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("ticketTypes", TicketType.values());
    }

    /** Check someone in (or undo it) from the list on the day. */
    @PostMapping("/{id}/check-in")
    public String checkIn(@ModelAttribute(name = "event", binding = false) Event event, @ModelAttribute(name = "item", binding = false) Attendee attendee) {
        attendee.setCheckedIn(!attendee.isCheckedIn());
        repository.save(attendee);
        return redirectToList(event);
    }

    /** Badges just went to print: everyone registered so far has one. */
    @PostMapping("/badges-printed")
    public String badgesPrinted(@ModelAttribute(name = "event", binding = false) Event event,
                                org.springframework.web.servlet.mvc.support.RedirectAttributes redirect) {
        List<Attendee> unprinted = repository.findByEventId(event.getId(), Sort.unsorted()).stream()
                .filter(a -> !a.isBadgePrinted()).toList();
        unprinted.forEach(a -> a.setBadgePrinted(true));
        repository.saveAll(unprinted);
        redirect.addFlashAttribute("flash", "Marked " + unprinted.size() + " badges as printed. Anyone added from now on gets a handwritten card.");
        return redirectToList(event);
    }
}
