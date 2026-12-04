package com.shipitcon.service;

import com.shipitcon.entity.Event;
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
        List<Task> tasks = RunUp.missingTasks(event(start), List.of());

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
        List<Task> tasks = RunUp.missingTasks(event(start), List.of());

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

        List<Task> tasks = RunUp.missingTasks(event, List.of(existing));

        assertThat(tasks).hasSize(RunUp.MILESTONES.size() - 1);
        assertThat(tasks).noneMatch(t -> t.getTitle().equals(RunUp.MILESTONES.get(0).title()));
    }

    @Test
    void addingTwiceAddsNothingTheSecondTime() {
        Event event = event(LocalDate.of(2027, 9, 3));
        List<Task> first = RunUp.missingTasks(event, List.of());

        assertThat(RunUp.missingTasks(event, first)).isEmpty();
    }

    @Test
    void newTasksBelongToTheEventAndStartAsToDo() {
        Event event = event(LocalDate.of(2027, 9, 3));

        assertThat(RunUp.missingTasks(event, List.of()))
                .allSatisfy(t -> {
                    assertThat(t.getEvent()).isSameAs(event);
                    assertThat(t.isDone()).isFalse();
                });
    }
}
