package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.RunUpPlan;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.service.EventStatusService;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Events: the home page picks one, each has a dashboard, and they're added and edited here. */
@Controller
public class EventController {

    private final Events events;
    private final EventRepository repository;
    private final EventStatusService status;
    private final Clock clock;
    private final RunUpPlan plan;
    private final TaskRepository tasks;

    public EventController(Events events, EventRepository repository, EventStatusService status, Clock clock,
                           RunUpPlan plan, TaskRepository tasks) {
        this.events = events;
        this.repository = repository;
        this.status = status;
        this.clock = clock;
        this.plan = plan;
        this.tasks = tasks;
    }

    @InitBinder("item")
    void bind(WebDataBinder binder) {
        binder.setDisallowedFields("id");
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    /** Opens the next edition to come, or the latest; with none yet, the form to add the first. */
    @GetMapping("/")
    public String home() {
        return Events.current(events.newestFirst(), LocalDate.now(clock))
                .map(e -> "redirect:/events/" + e.getId())
                .orElse("redirect:/events/new");
    }

    @GetMapping("/events")
    public String list() {
        return "events/list";
    }

    @GetMapping("/events/{eventId}")
    public String dashboard(@PathVariable long eventId, Model model) {
        Event event = events.get(eventId);
        model.addAttribute("event", event);
        model.addAttribute("module", "dashboard");
        model.addAttribute("status", status.status(event));
        model.addAttribute("outreach", status.outreach(event));
        model.addAttribute("dinner", status.dinner(event));
        model.addAttribute("benefits", status.benefits(event));
        return "events/dashboard";
    }

    @GetMapping("/events/new")
    public String newEvent(Model model) {
        Event event = new Event();
        event.setCity("Dublin");
        event.setName(Event.suggestedName("Dublin", LocalDate.now(clock).plusYears(1).getYear()));
        model.addAttribute("item", event);
        return "events/form";
    }

    @GetMapping("/events/{eventId}/edit")
    public String edit(@PathVariable long eventId, Model model) {
        Event event = events.get(eventId);
        model.addAttribute("item", event);
        model.addAttribute("event", event);
        model.addAttribute("module", "dashboard");
        return "events/form";
    }

    @PostMapping("/events/new")
    public String create(@Valid @ModelAttribute("item") Event item, BindingResult result, RedirectAttributes redirect) {
        nameIfBlank(item);
        checkDates(item, result);
        if (result.hasErrors()) {
            return "events/form";
        }
        Event saved = repository.save(item);
        // Every new event starts with the standard run-up (choosing the date, booking the venue…), so nothing is missed
        List<Task> runUp = plan.current().missingTasks(saved, List.of());
        tasks.saveAll(runUp);
        redirect.addFlashAttribute("flash", "Saved, with the " + runUp.size() + " tasks of the standard run-up. Check who's on each on Run-up.");
        return "redirect:/events/" + saved.getId();
    }

    /** The form sends every field, so it's bound to a fresh row, checked, then copied onto the stored one. */
    @PostMapping("/events/{eventId}/edit")
    public String update(@PathVariable long eventId, @Valid @ModelAttribute("item") Event item, BindingResult result,
                         RedirectAttributes redirect, Model model) {
        Event stored = events.get(eventId);
        model.addAttribute("event", stored);
        model.addAttribute("module", "dashboard");
        nameIfBlank(item);
        checkDates(item, result);
        if (result.hasErrors()) {
            return "events/form";
        }
        copy(item, stored);
        repository.save(stored);
        redirect.addFlashAttribute("flash", "Saved.");
        return "redirect:/events/" + stored.getId();
    }

    @PostMapping("/events/{eventId}/delete")
    public String delete(@PathVariable long eventId, RedirectAttributes redirect) {
        Event event = events.get(eventId);
        repository.delete(event);
        redirect.addFlashAttribute("flash", "Deleted " + event.getName() + " and everything in it.");
        return "redirect:/events";
    }

    /** A blank name becomes "ShipItCon <city> <year>", so the form only needs the city and the date. */
    private static void nameIfBlank(Event item) {
        if ((item.getName() == null || item.getName().isBlank()) && item.getStartsOn() != null) {
            item.setName(Event.suggestedName(item.getCity(), item.getYear()));
        }
    }

    private static void checkDates(Event item, BindingResult result) {
        if (item.getEndsOn() != null && item.getStartsOn() != null && item.getEndsOn().isBefore(item.getStartsOn())) {
            result.rejectValue("endsOn", "endsOn.beforeStart", "Can't end before it starts.");
        }
    }

    private static void copy(Event from, Event to) {
        to.setName(from.getName());
        to.setStartsOn(from.getStartsOn());
        to.setEndsOn(from.getEndsOn());
        to.setCity(from.getCity());
        to.setTheme(from.getTheme());
        to.setCapacity(from.getCapacity());
        to.setTicketPrice(from.getTicketPrice());
        to.setSpeakerTarget(from.getSpeakerTarget());
        to.setNotes(from.getNotes());
    }
}
