package com.shipitcon.controller;

import com.shipitcon.domain.GuestRole;
import com.shipitcon.domain.Rsvp;
import com.shipitcon.entity.DinnerGuest;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Speaker;
import com.shipitcon.repository.DinnerGuestRepository;
import com.shipitcon.repository.SpeakerDinnerRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.service.DinnerSummary;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Map;

/** The speaker dinner's guest list. The dinner itself (where, when, booked for how many) is {@link DinnerDetailsController}. */
@Controller
@RequestMapping("/events/{eventId}/dinner")
public class DinnerController extends ScopedCrudController<DinnerGuest> {

    private final SpeakerDinnerRepository dinners;
    private final SpeakerRepository speakers;

    public DinnerController(Events events, DinnerGuestRepository repository, SpeakerDinnerRepository dinners,
                            SpeakerRepository speakers) {
        super(events, "dinner", repository, Sort.by("role", "name"), DinnerGuest::new);
        this.dinners = dinners;
        this.speakers = speakers;
    }

    @Override
    protected void addListData(Event event, List<DinnerGuest> items, Model model) {
        var dinner = dinners.findByEventId(event.getId()).orElse(null);
        model.addAttribute("dinner", dinner);
        model.addAttribute("summary", DinnerSummary.of(dinner, items, speakers.findByEventId(event.getId(), Sort.by("name"))));
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("roles", GuestRole.values());
        model.addAttribute("answers", Rsvp.values());
        model.addAttribute("speakers", speakers.findByEventId(event.getId(), Sort.by("name")));
    }

    /** The speaker comes as {@code speakerId}: blank for none, else one of this event's speakers. */
    @Override
    protected void prepare(Event event, DinnerGuest item, Map<String, String> params, BindingResult result) {
        String id = params.get("speakerId");
        if (id == null) {
            return;
        }
        if (id.isBlank()) {
            item.setSpeaker(null);
            return;
        }
        Speaker speaker;
        try {
            speaker = speakers.findByIdAndEventId(Long.parseLong(id.trim()), event.getId()).orElse(null);
        } catch (NumberFormatException e) {
            speaker = null;
        }
        if (speaker == null) {
            result.rejectValue("speaker", "speaker.unknown", "Pick one of this event's speakers.");
        } else {
            item.setSpeaker(speaker);
        }
    }
}
