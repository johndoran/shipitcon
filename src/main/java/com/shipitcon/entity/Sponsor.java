package com.shipitcon.entity;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import com.shipitcon.team.Organiser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** A sponsor: the package, the money, and what they're bringing on the day. */
@Entity
@Getter
@Setter
public class Sponsor implements EventScoped, Owned, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    /** Who on the Team is on it. Loaded with the row: lists show the name, outside a transaction. */
    @ManyToOne(fetch = FetchType.EAGER)
    private Organiser owner;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SponsorTier tier = SponsorTier.GOLD;

    /** After party, Lunch and Learn and so on, on top of the level; null for none. */
    @Enumerated(EnumType.STRING)
    private NamedSponsorship namedSponsorship;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SponsorStatus status = SponsorStatus.PROSPECT;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal amountPaid;

    @Size(max = 200)
    private String contactName;

    @Email
    @Size(max = 200)
    private String contactEmail;

    /** What merch or leaflets they're sending (a 2022 lesson: get the list in advance). */
    @Size(max = 1000)
    private String merch;

    @Size(max = 2000)
    private String notes;

    @Override
    public String describe() {
        return "sponsor " + name;
    }
}
