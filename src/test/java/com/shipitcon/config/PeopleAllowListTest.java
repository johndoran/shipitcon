package com.shipitcon.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PeopleAllowListTest {

    private final PeopleAllowList list = new PeopleAllowList(" john@example.com , EA@Example.com,,tom@example.com ");

    @ParameterizedTest
    @ValueSource(strings = {"john@example.com", "JOHN@EXAMPLE.COM", " john@example.com ", "ea@example.com", "tom@example.com"})
    void theListedPeopleAreAllowedWhateverTheirCase(String email) {
        assertThat(list.allows(email)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"johnny@example.com", "john@example.co", "john@example.com.evil", "someone@example.com", "john"})
    void nobodyElseIs(String email) {
        assertThat(list.allows(email)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", ", ,"})
    void anEmptyListAllowsNobody(String value) {
        PeopleAllowList empty = new PeopleAllowList(value);

        assertThat(empty.isEmpty()).isTrue();
        assertThat(empty.allows("john@example.com")).isFalse();
        assertThat(empty.allows("")).isFalse();
    }

    @Test
    void blankEntriesAreIgnored() {
        assertThat(list.size()).isEqualTo(3);
    }
}
