package com.shipitcon.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** {@code @fmt} in templates: money and dates written one way everywhere. */
@Component("fmt")
public class ViewHelpers {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);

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
}
