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

/** One edition of ShipItCon. Everything but swag stock and lessons belongs to one. */
@Entity
@Getter
@Setter
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startsOn;

    /** Blank for a one-day conference. */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endsOn;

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
}
