package com.shipitcon.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** {@code @fmt} in templates: money and dates written one way everywhere. */
@Component("fmt")
public class ViewHelpers {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("EEE d", Locale.ENGLISH);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    /** €1,234.50; €1,234 when there are no cents; a dash for nothing. */
    public String eur(BigDecimal amount) {
        if (amount == null) {
            return "—";
        }
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        String pattern = rounded.stripTrailingZeros().scale() <= 0 ? "#,##0" : "#,##0.00";
        String text = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(rounded.abs());
        return (rounded.signum() < 0 ? "−€" : "€") + text;
    }

    public String day(LocalDate date) {
        return date == null ? "—" : DAY.format(date);
    }

    /** "Fri 3": a day within a month heading. */
    public String shortDay(LocalDate date) {
        return date == null ? "—" : SHORT_DAY.format(date);
    }

    /** "September 2027". */
    public String month(YearMonth month) {
        return month == null ? "—" : MONTH.format(month);
    }

    /** "Fri 3 Dec, 14:05": when something happened. */
    public String when(LocalDateTime at) {
        return at == null ? "—" : WHEN.format(at);
    }

    /** "19:30". */
    public String time(LocalTime at) {
        return at == null ? "—" : TIME.format(at);
    }
}
