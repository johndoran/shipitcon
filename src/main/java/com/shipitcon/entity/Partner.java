package com.shipitcon.entity;

import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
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
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A charity, community group or media partner we're asking to take part: a stand, a bucket, a talk, a mention. */
@Entity
@Getter
@Setter
public class Partner implements EventScoped, Owned, HasNotes, FollowsUp {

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
    private PartnerKind kind = PartnerKind.CHARITY;

    @NotNull
    @Enumerated(EnumType.STRING)
    private OutreachStatus status = OutreachStatus.TO_ASK;

    /** What they'll do on the day: "Stand and bucket collection", "Raffle proceeds go to them". */
    @Size(max = 300)
    private String involvement;

    /** Who of us is talking to them. */

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate followUpOn;

    @Size(max = 200)
    private String contactName;

    @Email
    @Size(max = 200)
    private String contactEmail;

    @Size(max = 50)
    private String contactPhone;

    /** For a charity: what we raised for them (raffle, buckets), filled in after. */
    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal raised;

    @Size(max = 2000)
    private String notes;

    @Override
    public boolean isSettled() {
        return status.settled();
    }

    @Override
    public String describe() {
        return name;
    }
}
