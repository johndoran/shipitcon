package com.shipitcon.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ViewHelpersTest {

    private final ViewHelpers fmt = new ViewHelpers();

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1234.5    | €1,234.50",
            "1234      | €1,234",
            "1234.00   | €1,234",
            "0         | €0",
            "0.005     | €0.01",
            "-7600     | −€7,600",
            "1000000.1 | €1,000,000.10"
    })
    void euros(String amount, String expected) {
        assertThat(fmt.eur(new BigDecimal(amount))).isEqualTo(expected);
    }

    @org.junit.jupiter.api.Test
    void nothingIsADash() {
        assertThat(fmt.eur(null)).isEqualTo("—");
        assertThat(fmt.day(null)).isEqualTo("—");
    }

    @org.junit.jupiter.api.Test
    void daysAreWrittenTheSameEverywhere() {
        assertThat(fmt.day(LocalDate.of(2027, 9, 3))).isEqualTo("Fri 3 Sep 2027");
        assertThat(fmt.shortDay(LocalDate.of(2027, 9, 3))).isEqualTo("Fri 3");
        assertThat(fmt.month(java.time.YearMonth.of(2027, 9))).isEqualTo("September 2027");
        assertThat(fmt.month(null)).isEqualTo("—");
    }
}
