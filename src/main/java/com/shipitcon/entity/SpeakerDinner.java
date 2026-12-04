package com.shipitcon.entity;

import com.shipitcon.domain.DinnerStatus;
import com.shipitcon.team.Organiser;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/** The speaker dinner: at most one per event. Its guests are {@link DinnerGuest} rows. */
@Entity
@Getter
@Setter
public class SpeakerDinner implements Owned, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    @Size(max = 200)
    private String venue;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dinnerOn;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startsAt;

    /** How many the booking is for. */
    @Min(0)
    private Integer tableFor;

    @NotNull
    @Enumerated(EnumType.STRING)
    private DinnerStatus status = DinnerStatus.NOT_BOOKED;

    @ManyToOne(fetch = FetchType.EAGER)
    private Organiser owner;

    @Size(max = 2000)
    private String notes;
}
