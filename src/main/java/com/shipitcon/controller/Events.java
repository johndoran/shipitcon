package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.repository.EventRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Finding editions: by id (404 when missing), every one newest first, and the one to open by default. */
@Component
public class Events {

    private final EventRepository repository;

    public Events(EventRepository repository) {
        this.repository = repository;
    }

    public Event get(long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public List<Event> newestFirst() {
        return repository.findAll(Sort.by(Sort.Direction.DESC, "startsOn"));
    }

    /** Every event grouped by its year, latest year first; within a year, by date. */
    public Map<Integer, List<Event>> byYear() {
        return byYear(newestFirst());
    }

    public static Map<Integer, List<Event>> byYear(List<Event> events) {
        Map<Integer, List<Event>> years = new TreeMap<>(Comparator.reverseOrder());
        events.stream()
                .sorted(Comparator.comparing(Event::getStartsOn).thenComparing(Event::getCity, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(e -> years.computeIfAbsent(e.getYear(), y -> new ArrayList<>()).add(e));
        return years;
    }

    /** One year's events by date; 404 when the year has none. */
    public List<Event> inYear(int year) {
        List<Event> events = byYear().get(year);
        if (events == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return events;
    }

    /** The next edition still to come (soonest first), else the most recent one. */
    public static Optional<Event> current(List<Event> events, LocalDate today) {
        Optional<Event> next = events.stream()
                .filter(e -> !lastDay(e).isBefore(today))
                .min(Comparator.comparing(Event::getStartsOn));
        return next.isPresent() ? next : events.stream().max(Comparator.comparing(Event::getStartsOn));
    }

    private static LocalDate lastDay(Event event) {
        return event.getEndsOn() != null ? event.getEndsOn() : event.getStartsOn();
    }
}
