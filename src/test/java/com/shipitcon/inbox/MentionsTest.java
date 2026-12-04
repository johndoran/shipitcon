package com.shipitcon.inbox;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MentionsTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "@tom can you call them?|tom",
            "Ask @Tom.|tom",
            "(@ea) has the quote|ea",
            "Over to @john, then @tom|john,tom",
            "@john @john twice|john",
            "@first.last knows|first.last",
            "line one\\n@ea on line two|ea"
    })
    void tagsAreFound(String text, String expected) {
        assertThat(Mentions.in(text.replace("\\n", "\n"))).containsExactly(expected.split(","));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mail tom@example.com", "no tags here", "@", "@a is too short", "a@b", "email@ea"})
    void nearMissesAreNotTags(String text) {
        assertThat(Mentions.in(text)).isEmpty();
    }

    @Test
    void nothingIsNoTags() {
        assertThat(Mentions.in(null)).isEmpty();
    }

    @Test
    void onlyNewTagsCountAsAdded() {
        assertThat(Mentions.added("@tom has it", "@tom has it, @ea check")).containsExactly("ea");
        assertThat(Mentions.added(null, "@tom")).containsExactly("tom");
        assertThat(Mentions.added("@tom", "@tom edited")).isEmpty();
        assertThat(Mentions.added("@tom", null)).isEmpty();
    }
}
