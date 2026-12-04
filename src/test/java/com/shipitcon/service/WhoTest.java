package com.shipitcon.service;

import com.shipitcon.entity.Task;
import com.shipitcon.team.Organiser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WhoTest {

    static Task task(String title, String username) {
        Task t = new Task();
        t.setTitle(title);
        if (username != null) {
            Organiser o = new Organiser();
            o.setUsername(username);
            t.setOwner(o);
        }
        return t;
    }

    static final List<Task> TASKS = List.of(task("Book venue", "john"), task("Invite speakers", "tom"), task("Nobody's", null));

    @ParameterizedTest
    @ValueSource(strings = {"tom", "TOM", " tom "})
    void keepsOnePersonsThingsInAnyCase(String who) {
        assertThat(Who.keep(TASKS, who)).extracting(Task::getTitle).containsExactly("Invite speakers");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void blankKeepsEverything(String who) {
        assertThat(Who.keep(TASKS, who)).hasSize(3);
    }

    @Test
    void someoneWithNothingGetsNothingNotEverything() {
        assertThat(Who.keep(TASKS, "ea")).isEmpty();
    }
}
