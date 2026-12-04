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

    @Test
    void eventsAreGroupedByTheYearTheyStartInLatestYearFirstByDateWithin() {
        Event dublin = event("Dublin 2027", LocalDate.of(2027, 9, 3), null);
        dublin.setCity("Dublin");
        Event belfast = event("Belfast 2027", LocalDate.of(2027, 6, 10), null);
        belfast.setCity("Belfast");
        Event newYearsEve = event("Crosses the year", LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1));
        Event next = event("Dublin 2028", LocalDate.of(2028, 9, 1), null);

        var years = Events.byYear(List.of(dublin, next, belfast, newYearsEve));

        assertThat(years.keySet()).containsExactly(2028, 2027, 2026);
        assertThat(years.get(2027)).extracting(Event::getName).containsExactly("Belfast 2027", "Dublin 2027");
        assertThat(years.get(2026)).extracting(Event::getName).containsExactly("Crosses the year");
    }

    @Test
    void theSuggestedNameIsShipItConCityYear() {
        assertThat(Event.suggestedName(" Belfast ", 2027)).isEqualTo("ShipItCon Belfast 2027");
        assertThat(Event.suggestedName("", 2027)).isEqualTo("ShipItCon 2027");
        assertThat(Event.suggestedName(null, 2027)).isEqualTo("ShipItCon 2027");
    }
}
