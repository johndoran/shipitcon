package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EventsTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 1);

    private static Event event(String name, LocalDate starts, LocalDate ends) {
        Event e = new Event();
        e.setName(name);
        e.setStartsOn(starts);
        e.setEndsOn(ends);
        return e;
    }

    @Test
    void theNextEditionToComeIsOpened() {
        List<Event> events = List.of(
                event("2028", LocalDate.of(2028, 9, 1), null),
                event("2027", LocalDate.of(2027, 9, 3), null),
                event("2026", LocalDate.of(2026, 9, 4), null));

        assertThat(Events.current(events, TODAY)).get().extracting(Event::getName).isEqualTo("2027");
    }

    @Test
    void anEditionStillRunningCountsAsToCome() {
        List<Event> events = List.of(
                event("running", TODAY.minusDays(1), TODAY),
                event("later", TODAY.plusDays(200), null));

        assertThat(Events.current(events, TODAY)).get().extracting(Event::getName).isEqualTo("running");
    }

    @Test
    void withNothingToComeTheLatestIsOpened() {
        List<Event> events = List.of(
                event("2025", LocalDate.of(2025, 9, 5), null),
                event("2026", LocalDate.of(2026, 9, 4), null));

        assertThat(Events.current(events, TODAY)).get().extracting(Event::getName).isEqualTo("2026");
    }

    @Test
    void withNoEditionsThereIsNothingToOpen() {
        assertThat(Events.current(List.of(), TODAY)).isEmpty();
    }
}
