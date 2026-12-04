package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/** Every page's header lists the editions, to switch between them. */
@ControllerAdvice(assignableTypes = {EventController.class, CrudController.class})
public class NavAdvice {

    private final Events events;

    public NavAdvice(Events events) {
        this.events = events;
    }

    @ModelAttribute("allEvents")
    public List<Event> allEvents() {
        return events.newestFirst();
    }
}
