package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;

/** Every page's header lists the events by year, to switch between them. */
@ControllerAdvice(assignableTypes = {EventController.class, CrudController.class, YearController.class, TimelineController.class,
        DinnerDetailsController.class, com.shipitcon.inbox.InboxController.class})
public class NavAdvice {

    private final Events events;

    public NavAdvice(Events events) {
        this.events = events;
    }

    @ModelAttribute("allEvents")
    public List<Event> allEvents() {
        return events.newestFirst();
    }

    @ModelAttribute("eventsByYear")
    public Map<Integer, List<Event>> eventsByYear() {
        return events.byYear();
    }
}
