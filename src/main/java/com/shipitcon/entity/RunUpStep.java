package com.shipitcon.entity;

import com.shipitcon.domain.Area;
import com.shipitcon.team.Organiser;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** One step of the standard run-up plan: what, how many days before the event, and who usually does it. Shared by every event. */
@Entity
@Getter
@Setter
public class RunUpStep implements Owned {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 300)
    private String title;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Area area = Area.GENERAL;

    /** 0 is the first day; negative is after the event. */
    @NotNull
    @Min(-60)
    @Max(400)
    private Integer daysBefore = 30;

    @ManyToOne(fetch = FetchType.EAGER)
    private Organiser owner;
}
