package com.shipitcon.service;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.RunUpStep;
import com.shipitcon.entity.Task;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RunUpTest {

    private static Event event(LocalDate startsOn) {
        Event event = new Event();
        event.setStartsOn(startsOn);
        return event;
    }

    @Test
    void everyMilestoneIsDatedBackFromTheFirstDay() {
        LocalDate start = LocalDate.of(2027, 9, 3);
        List<Task> tasks = RunUp.STARTING.missingTasks(event(start), List.of());

        assertThat(tasks).hasSize(RunUp.MILESTONES.size());
        for (int i = 0; i < tasks.size(); i++) {
            RunUp.Milestone m = RunUp.MILESTONES.get(i);
            assertThat(tasks.get(i).getTitle()).isEqualTo(m.title());
            assertThat(tasks.get(i).getArea()).isEqualTo(m.area());
            assertThat(tasks.get(i).getDueOn()).isEqualTo(start.minusDays(m.daysBefore()));
        }
    }

    @Test
    void theDayItselfAndTheWeekAfterAreIncluded() {
        LocalDate start = LocalDate.of(2027, 9, 3);
        List<Task> tasks = RunUp.STARTING.missingTasks(event(start), List.of());

        assertThat(tasks).anyMatch(t -> t.getDueOn().equals(start));
        assertThat(tasks).anyMatch(t -> t.getDueOn().isAfter(start));
    }

    @Test
    void milestonesAreInDateOrder() {
        List<Integer> days = RunUp.MILESTONES.stream().map(RunUp.Milestone::daysBefore).toList();
        assertThat(days).isSortedAccordingTo((a, b) -> Integer.compare(b, a));
    }

    @Test
    void aTaskAlreadyThereIsNotAddedAgainWhateverItsCaseOrSpacing() {
        Event event = event(LocalDate.of(2027, 9, 3));
        Task existing = new Task();
        existing.setTitle("  " + RunUp.MILESTONES.get(0).title().toUpperCase() + " ");

        List<Task> tasks = RunUp.STARTING.missingTasks(event, List.of(existing));

        assertThat(tasks).hasSize(RunUp.MILESTONES.size() - 1);
        assertThat(tasks).noneMatch(t -> t.getTitle().equals(RunUp.MILESTONES.get(0).title()));
    }

    @Test
    void addingTwiceAddsNothingTheSecondTime() {
        Event event = event(LocalDate.of(2027, 9, 3));
        List<Task> first = RunUp.STARTING.missingTasks(event, List.of());

        assertThat(RunUp.STARTING.missingTasks(event, first)).isEmpty();
    }

    @Test
    void newTasksBelongToTheEventAndStartAsToDo() {
        Event event = event(LocalDate.of(2027, 9, 3));

        assertThat(RunUp.STARTING.missingTasks(event, List.of()))
                .allSatisfy(t -> {
                    assertThat(t.getEvent()).isSameAs(event);
                    assertThat(t.isDone()).isFalse();
                });
    }

    @Test
    void storedStepsGiveEachTaskToTheStepsPersonAndADuplicateTitleIsAddedOnce() {
        com.shipitcon.team.Organiser tom = new com.shipitcon.team.Organiser();
        RunUpStep speakers = step("Invite keynote speakers", com.shipitcon.domain.Area.SPEAKERS, 210, tom);
        RunUpStep again = step(" invite KEYNOTE speakers", com.shipitcon.domain.Area.SPEAKERS, 200, null);
        RunUpStep after = step("Send the photos round", com.shipitcon.domain.Area.GENERAL, -7, null);
        LocalDate start = LocalDate.of(2027, 9, 3);

        List<Task> tasks = RunUp.of(List.of(speakers, again, after)).missingTasks(event(start), List.of());

        assertThat(tasks).extracting(Task::getTitle).containsExactly("Invite keynote speakers", "Send the photos round");
        assertThat(tasks.get(0).getOwner()).isSameAs(tom);
        assertThat(tasks.get(0).getDueOn()).isEqualTo(start.minusDays(210));
        assertThat(tasks.get(1).getOwner()).isNull();
        assertThat(tasks.get(1).getDueOn()).isEqualTo(start.plusDays(7));
    }

    private static RunUpStep step(String title, com.shipitcon.domain.Area area, int days, com.shipitcon.team.Organiser owner) {
        RunUpStep s = new RunUpStep();
        s.setTitle(title);
        s.setArea(area);
        s.setDaysBefore(days);
        s.setOwner(owner);
        return s;
    }
}
