package com.shipitcon.controller;

import com.shipitcon.domain.SlotKind;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.ScheduleSlot;
import com.shipitcon.entity.Speaker;
import com.shipitcon.repository.ScheduleSlotRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.service.ScheduleCheck;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The schedule, day by day, with clashes and unconfirmed speakers flagged. */
@Controller
@RequestMapping("/events/{eventId}/schedule")
public class ScheduleController extends ScopedCrudController<ScheduleSlot> {

    private final SpeakerRepository speakers;

    public ScheduleController(Events events, ScheduleSlotRepository repository, SpeakerRepository speakers) {
        super(events, "schedule", repository, Sort.by("date", "startsAt", "id"), ScheduleSlot::new);
        this.speakers = speakers;
    }

    @InitBinder("item")
    void bindSlot(WebDataBinder binder) {
        // The speaker is picked by id and checked against this edition in prepare(), never bound directly.
        binder.setDisallowedFields("id", "event", "event.*", "speaker", "speaker.*");
    }

    @Override
    protected ScheduleSlot create(Event event) {
        ScheduleSlot slot = super.create(event);
        slot.setDate(event.getStartsOn());
        return slot;
    }

    @Override
    protected void addListData(Event event, List<ScheduleSlot> items, Model model) {
        Map<LocalDate, List<ScheduleSlot>> days = items.stream()
                .collect(Collectors.groupingBy(ScheduleSlot::getDate, LinkedHashMap::new, Collectors.toList()));
        model.addAttribute("days", days);
        model.addAttribute("problems", ScheduleCheck.check(items).stream()
                .collect(Collectors.groupingBy(ScheduleCheck.Problem::slotId,
                        Collectors.mapping(ScheduleCheck.Problem::message, Collectors.toList()))));
        model.addAttribute("mainStage", ScheduleCheck.MAIN_STAGE);
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("kinds", SlotKind.values());
        model.addAttribute("speakers", speakers.findByEventId(event.getId(), Sort.by("name")));
    }

    @Override
    protected void prepare(Event event, ScheduleSlot slot, Map<String, String> params, BindingResult result) {
        String speakerId = params.get("speakerId");
        if (speakerId == null || speakerId.isBlank()) {
            slot.setSpeaker(null);
        } else {
            try {
                Speaker speaker = speakers.findByIdAndEventId(Long.parseLong(speakerId), event.getId()).orElse(null);
                if (speaker == null) {
                    result.rejectValue("speaker", "speaker.unknown", "Pick one of this edition's speakers.");
                }
                slot.setSpeaker(speaker);
            } catch (NumberFormatException e) {
                result.rejectValue("speaker", "speaker.unknown", "Pick one of this edition's speakers.");
            }
        }
        if (slot.getStartsAt() != null && slot.getEndsAt() != null && !slot.getEndsAt().isAfter(slot.getStartsAt())) {
            result.rejectValue("endsAt", "endsAt.beforeStart", "Has to end after it starts.");
        }
    }
}
