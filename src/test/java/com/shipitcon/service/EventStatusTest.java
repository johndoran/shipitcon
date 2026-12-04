package com.shipitcon.service;

import com.shipitcon.domain.LessonStatus;
import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.domain.TaskStatus;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Lesson;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.SwagItem;
import com.shipitcon.entity.Task;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EventStatusTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 1);
    private static final BudgetSummary NO_MONEY = BudgetSummary.of(List.of(), List.of(), List.of(), null);

    private static Event event(LocalDate startsOn) {
        Event e = new Event();
        e.setStartsOn(startsOn);
        e.setSpeakerTarget(10);
        e.setCapacity(400);
        return e;
    }

    private static Task task(String title, LocalDate due, TaskStatus status) {
        Task t = new Task();
        t.setTitle(title);
        t.setDueOn(due);
        t.setStatus(status);
        return t;
    }

    private static Speaker speaker(SpeakerStatus status, boolean travel, boolean flight, boolean hotel, boolean thanked) {
        Speaker s = new Speaker();
        s.setStatus(status);
        s.setTravelNeeded(travel);
        s.setTravelBooked(flight);
        s.setHotelBooked(hotel);
        s.setThankYouSent(thanked);
        return s;
    }

    private static EventStatus status(Event event, List<Task> tasks, List<Speaker> speakers, List<Attendee> attendees) {
        return EventStatus.of(event, TODAY, tasks, speakers, attendees, NO_MONEY, 0, List.of(), List.of());
    }

    @Test
    void overdueIsNotDoneAndDueBeforeToday() {
        List<Task> tasks = List.of(
                task("yesterday", TODAY.minusDays(1), TaskStatus.TODO),
                task("yesterday, in progress", TODAY.minusDays(2), TaskStatus.DOING),
                task("yesterday, done", TODAY.minusDays(1), TaskStatus.DONE),
                task("today", TODAY, TaskStatus.TODO),
                task("undated", null, TaskStatus.TODO));

        EventStatus status = status(event(TODAY.plusDays(100)), tasks, List.of(), List.of());

        assertThat(status.overdue()).extracting(Task::getTitle).containsExactly("yesterday, in progress", "yesterday");
        assertThat(status.tasksOpen()).isEqualTo(4);
    }

    @Test
    void dueSoonRunsFromTodayToFourteenDaysOutInclusive() {
        List<Task> tasks = List.of(
                task("day 14", TODAY.plusDays(EventStatus.DUE_SOON_DAYS), TaskStatus.TODO),
                task("today", TODAY, TaskStatus.TODO),
                task("day 15", TODAY.plusDays(EventStatus.DUE_SOON_DAYS + 1), TaskStatus.TODO),
                task("day 3, done", TODAY.plusDays(3), TaskStatus.DONE));

        EventStatus status = status(event(TODAY.plusDays(100)), tasks, List.of(), List.of());

        assertThat(status.dueSoon()).extracting(Task::getTitle).containsExactly("today", "day 14");
    }

    @Test
    void daysToGoCountsDownAndGoesNegativeAfterwards() {
        assertThat(status(event(TODAY.plusDays(30)), List.of(), List.of(), List.of()).daysToGo()).isEqualTo(30);
        assertThat(status(event(TODAY), List.of(), List.of(), List.of()).daysToGo()).isZero();
        assertThat(status(event(TODAY.minusDays(2)), List.of(), List.of(), List.of()).daysToGo()).isEqualTo(-2);
    }

    @Test
    void speakersAreCountedByWhereTheyAre() {
        List<Speaker> speakers = List.of(
                speaker(SpeakerStatus.CONFIRMED, true, true, false, false),   // hotel to book
                speaker(SpeakerStatus.CONFIRMED, true, true, true, false),    // all booked
                speaker(SpeakerStatus.CONFIRMED, false, false, false, false), // local
                speaker(SpeakerStatus.INVITED, true, false, false, false),    // not confirmed: travel not owed yet
                speaker(SpeakerStatus.SUBMITTED, false, false, false, false),
                speaker(SpeakerStatus.SHORTLISTED, false, false, false, false),
                speaker(SpeakerStatus.PROSPECT, false, false, false, false),
                speaker(SpeakerStatus.DECLINED, false, false, false, false));

        EventStatus status = status(event(TODAY.plusDays(30)), List.of(), speakers, List.of());

        assertThat(status.speakersConfirmed()).isEqualTo(3);
        assertThat(status.speakersInPipeline()).isEqualTo(3);
        assertThat(status.travelOutstanding()).isEqualTo(1);
        assertThat(status.speakerTarget()).isEqualTo(10);
    }

    @Test
    void thankYousAreOwedOnlyOnceTheEventHasStarted() {
        List<Speaker> speakers = List.of(
                speaker(SpeakerStatus.CONFIRMED, false, false, false, false),
                speaker(SpeakerStatus.CONFIRMED, false, false, false, true),
                speaker(SpeakerStatus.DECLINED, false, false, false, false));

        assertThat(status(event(TODAY.plusDays(1)), List.of(), speakers, List.of()).thankYousOwed()).isZero();
        assertThat(status(event(TODAY), List.of(), speakers, List.of()).thankYousOwed()).isEqualTo(1);
    }

    @Test
    void badgesAndTShirtSizesComeFromRegistration() {
        Attendee printed = new Attendee();
        printed.setBadgePrinted(true);
        printed.setTshirtSize(" m ");
        Attendee late = new Attendee();
        late.setTshirtSize("M");
        Attendee noSize = new Attendee();
        noSize.setTshirtSize(" ");

        EventStatus status = status(event(TODAY.plusDays(5)), List.of(), List.of(), List.of(printed, late, noSize));

        assertThat(status.attendees()).isEqualTo(3);
        assertThat(status.badgesToWrite()).isEqualTo(2);
        assertThat(status.tshirtSizes()).isEqualTo(Map.of("M", 2L));
    }

    @Test
    void swagRunsLowBelowItsReorderLevelAndOpenLessonsAreCounted() {
        SwagItem low = new SwagItem();
        low.setInStock(9);
        low.setReorderBelow(10);
        SwagItem atLevel = new SwagItem();
        atLevel.setInStock(10);
        atLevel.setReorderBelow(10);
        SwagItem noLevel = new SwagItem();
        noLevel.setInStock(0);
        Lesson open = new Lesson();
        Lesson done = new Lesson();
        done.setStatus(LessonStatus.APPLIED);

        EventStatus status = EventStatus.of(event(TODAY.plusDays(5)), TODAY, List.of(), List.of(), List.of(), NO_MONEY, 2,
                List.of(low, atLevel, noLevel), List.of(open, done));

        assertThat(status.swagLow()).isEqualTo(1);
        assertThat(status.openLessons()).isEqualTo(1);
        assertThat(status.scheduleProblems()).isEqualTo(2);
    }
}
