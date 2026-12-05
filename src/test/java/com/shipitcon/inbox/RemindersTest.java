package com.shipitcon.inbox;

import com.shipitcon.service.Timeline;
import com.shipitcon.service.Timeline.Entry;
import com.shipitcon.service.Timeline.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RemindersTest {

    static final LocalDate TODAY = LocalDate.of(2027, 3, 10);

    static Entry entry(String title, int daysFromToday, Kind kind, boolean done) {
        LocalDate date = TODAY.plusDays(daysFromToday);
        return new Entry(date, kind, title, null, "Tom", "tasks/1", done, !done && !kind.isFixed() && date.isBefore(TODAY));
    }

    @ParameterizedTest
    @CsvSource({
            "-30, true", "-1, true", "0, true", "7, true", "8, false", "60, false"})
    void lateOrDueWithinAWeekIsMentioned(int days, boolean mentioned) {
        assertThat(Reminders.pick(List.of(entry("Book the venue", days, Kind.TASK, false)), TODAY)).hasSize(mentioned ? 1 : 0);
    }

    @Test
    void doneThingsAndFixedDatesAreNot() {
        assertThat(Reminders.pick(List.of(
                entry("Done already", -2, Kind.TASK, true),
                entry("ShipItCon Dublin", 3, Kind.EVENT, false),
                entry("Speaker dinner", 2, Kind.DINNER, false)), TODAY)).isEmpty();
    }

    @Test
    void lateComesFirstThenByDate() {
        List<Entry> picked = Reminders.pick(List.of(
                entry("Soon", 2, Kind.TASK, false),
                entry("Today", 0, Kind.PARTNER, false),
                entry("Very late", -20, Kind.BENEFIT, false),
                entry("A bit late", -1, Kind.PRIZE, false)), TODAY);
        assertThat(picked).extracting(Entry::title).containsExactly("Very late", "A bit late", "Today", "Soon");
    }

    @Test
    void theEmailSaysWhatsLateAndLinksWhenTheAppsAddressIsKnown() {
        List<Reminders.ForEvent> events = List.of(new Reminders.ForEvent("ShipItCon Dublin 2027", 4,
                Reminders.pick(List.of(entry("Invite keynote speakers", -3, Kind.TASK, false), entry("Book travel", 0, Kind.TASK, false)), TODAY)));

        assertThat(Reminders.subject(events)).isEqualTo("ShipItCon: 1 late, 1 due this week");
        String body = Reminders.body("Tom", events, TODAY, path -> "https://hq.example" + path);
        assertThat(body).startsWith("Hi Tom,")
                .contains("ShipItCon Dublin 2027")
                .contains("- LATE, was due Sun 7 Mar: Invite keynote speakers\n  https://hq.example/events/4/tasks/1")
                .contains("- Due Wed 10 Mar (today): Book travel")
                .endsWith("Tick things off in ShipItCon HQ: https://hq.example/\n");
        assertThat(Reminders.body("Tom", events, TODAY, path -> null)).doesNotContain("http").endsWith("ShipItCon HQ.\n");
    }

    @Test
    void theSubjectLeavesOutWhatThereIsNoneOf() {
        assertThat(Reminders.subject(List.of(new Reminders.ForEvent("E", 1, List.of(entry("Soon", 1, Kind.TASK, false))))))
                .isEqualTo("ShipItCon: 1 due this week");
    }
}
