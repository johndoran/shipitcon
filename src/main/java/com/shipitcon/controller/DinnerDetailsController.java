package com.shipitcon.controller;

import com.shipitcon.domain.DinnerStatus;
import com.shipitcon.domain.GuestRole;
import com.shipitcon.domain.Rsvp;
import com.shipitcon.entity.DinnerGuest;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.SpeakerDinner;
import com.shipitcon.inbox.Notifications;
import com.shipitcon.repository.DinnerGuestRepository;
import com.shipitcon.repository.SpeakerDinnerRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.service.DinnerSummary;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

/**
 * The speaker dinner itself, one per event: where, when, booked for how many, and who's on it. Saved the first time
 * the form is. Also "Add every confirmed speaker", which puts each confirmed speaker not already on the list onto it.
 */
@Controller
@RequestMapping("/events/{eventId}/dinner")
public class DinnerDetailsController {

    private final Events events;
    private final SpeakerDinnerRepository dinners;
    private final DinnerGuestRepository guests;
    private final SpeakerRepository speakers;
    private final OrganiserRepository organisers;
    private final Team team;
    private final Notifications notifications;

    public DinnerDetailsController(Events events, SpeakerDinnerRepository dinners, DinnerGuestRepository guests,
                                   SpeakerRepository speakers, OrganiserRepository organisers, Team team,
                                   Notifications notifications) {
        this.events = events;
        this.dinners = dinners;
        this.guests = guests;
        this.speakers = speakers;
        this.organisers = organisers;
        this.team = team;
        this.notifications = notifications;
    }

    @InitBinder("item")
    void bind(WebDataBinder binder) {
        binder.setDisallowedFields("id", "event", "event.*", "owner", "owner.*");
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @ModelAttribute("event")
    public Event event(@PathVariable long eventId) {
        return events.get(eventId);
    }

    @ModelAttribute("module")
    public String module() {
        return "dinner";
    }

    /** The dinner, and how it looked before this request bound the form onto it (for who to tell after a save). */
    @ModelAttribute("item")
    public SpeakerDinner item(@ModelAttribute(name = "event", binding = false) Event event, HttpServletRequest request) {
        SpeakerDinner dinner = dinners.findByEventId(event.getId()).orElseGet(() -> {
            SpeakerDinner d = new SpeakerDinner();
            d.setEvent(event);
            return d;
        });
        request.setAttribute(BEFORE, dinner.getId() == null ? Notifications.Before.NEW : Notifications.Before.of(dinner));
        return dinner;
    }

    private static final String BEFORE = DinnerDetailsController.class.getName() + ".before";

    @GetMapping("/details")
    public String form(Model model) {
        addFormData(model);
        return "dinner/details";
    }

    @PostMapping("/details")
    public String save(@ModelAttribute(name = "event", binding = false) Event event,
                       @Valid @ModelAttribute("item") SpeakerDinner item, BindingResult result,
                       @RequestParam(required = false) String ownerId, Model model, RedirectAttributes redirect,
                       HttpServletRequest request, Principal principal) {
        Notifications.Before before = (Notifications.Before) request.getAttribute(BEFORE);
        pickOwner(item, ownerId, result);
        if (result.hasErrors()) {
            addFormData(model);
            return "dinner/details";
        }
        dinners.save(item);
        notifications.afterSave(event, item, before == null ? Notifications.Before.NEW : before, "the speaker dinner",
                "/events/" + event.getId() + "/dinner", principal == null ? null : principal.getName());
        redirect.addFlashAttribute("flash", "Saved.");
        return "redirect:/events/" + event.getId() + "/dinner";
    }

    @PostMapping("/invite-speakers")
    @Transactional
    public String inviteSpeakers(@ModelAttribute(name = "event", binding = false) Event event, RedirectAttributes redirect) {
        List<DinnerGuest> list = guests.findByEventId(event.getId(), Sort.unsorted());
        SpeakerDinner dinner = dinners.findByEventId(event.getId()).orElse(null);
        var missing = DinnerSummary.of(dinner, list, speakers.findByEventId(event.getId(), Sort.by("name"))).speakersNotOnList();
        missing.forEach(s -> {
            DinnerGuest g = new DinnerGuest();
            g.setEvent(event);
            g.setName(s.getName());
            g.setRole(GuestRole.SPEAKER);
            g.setRsvp(Rsvp.NOT_ASKED);
            g.setSpeaker(s);
            guests.save(g);
        });
        redirect.addFlashAttribute("flash", missing.isEmpty() ? "Every confirmed speaker is already on the list."
                : "Added " + missing.size() + (missing.size() == 1 ? " speaker." : " speakers."));
        return "redirect:/events/" + event.getId() + "/dinner";
    }

    private void addFormData(Model model) {
        model.addAttribute("statuses", DinnerStatus.values());
        model.addAttribute("organisers", team.everyone());
    }

    private void pickOwner(SpeakerDinner item, String ownerId, BindingResult result) {
        if (ownerId == null) {
            return;
        }
        if (ownerId.isBlank()) {
            item.setOwner(null);
            return;
        }
        Optional<Organiser> owner;
        try {
            owner = organisers.findById(Long.parseLong(ownerId.trim()));
        } catch (NumberFormatException e) {
            owner = Optional.empty();
        }
        owner.ifPresentOrElse(item::setOwner, () -> result.rejectValue("owner", "owner.unknown", "Pick someone on the Team."));
    }
}
