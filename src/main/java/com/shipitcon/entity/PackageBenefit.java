package com.shipitcon.entity;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorTier;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * One line of a standard package: what a level, or a named sponsorship, gets, and how many days before the event it's
 * due. Exactly one of {@code tier} and {@code namedSponsorship} is set. Shared by every event.
 */
@Entity
@Getter
@Setter
public class PackageBenefit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private SponsorTier tier;

    @Enumerated(EnumType.STRING)
    private NamedSponsorship namedSponsorship;

    @NotBlank
    @Size(max = 300)
    private String what;

    /** 0 is the day of the event. */
    @NotNull
    @Min(0)
    @Max(365)
    private Integer daysBefore = 14;
}
