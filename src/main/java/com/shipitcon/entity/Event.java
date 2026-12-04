package com.shipitcon.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One ShipItCon: one city, one date, e.g. "ShipItCon Belfast 2027". A year can have several (Belfast and Dublin
 * 2027 are two events), grouped by the year they start in; there's no separate year table because nothing is
 * stored per year, only shown per year. Everything but swag stock and lessons belongs to one event, and an event
 * can have several venues (main, speaker dinner, after party) on Venue &amp; suppliers.
 */
@Entity
@Getter
@Setter
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Blank on the form means "ShipItCon <city> <year>". */
    @Size(max = 200)
    private String name;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startsOn;

    /** Blank for a one-day conference. */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endsOn;

    @NotBlank
    @Size(max = 100)
    private String city;

    @Size(max = 300)
    private String theme;

    @Min(0)
    private Integer capacity;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal ticketPrice;

    /** How many speakers the programme needs. */
    @Min(0)
    private Integer speakerTarget;

    @Size(max = 2000)
    private String notes;

    /** The ShipItCon year it belongs to: the year it starts in. */
    public Integer getYear() {
        return startsOn == null ? null : startsOn.getYear();
    }

    /** The name ShipItCon's events are given: "ShipItCon Dublin 2027". */
    public static String suggestedName(String city, int year) {
        return "ShipItCon " + (city == null || city.isBlank() ? "" : city.trim() + " ") + year;
    }
}
