package com.shipitcon.team;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class TeamRulesTest {

    @ParameterizedTest
    @CsvSource({"john,john", "'  John ',john", "TOM.K,tom.k", "ea,ea"})
    void usernamesAreTrimmedAndLowerCased(String raw, String expected) {
        assertThat(TeamRules.normaliseUsername(raw)).isEqualTo(expected);
        assertThat(TeamRules.usernameProblem(raw)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"j", "john doran", "john@phorest", "jöhn", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void badUsernamesAreRefused(String raw) {
        assertThat(TeamRules.usernameProblem(raw)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0123456789", "a long passphrase with spaces"})
    void passwordsOfTenOrMoreAreFine(String password) {
        assertThat(TeamRules.passwordProblem(password)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"123456789", "short"})
    void shorterPasswordsAreRefused(String password) {
        assertThat(TeamRules.passwordProblem(password)).hasValue("At least 10 characters.");
    }

    @org.junit.jupiter.api.Test
    void veryLongPasswordsAreRefused() {
        assertThat(TeamRules.passwordProblem("x".repeat(TeamRules.MAX_PASSWORD))).isEmpty();
        assertThat(TeamRules.passwordProblem("x".repeat(TeamRules.MAX_PASSWORD + 1))).isPresent();
    }
}
