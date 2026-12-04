package com.shipitcon.entity;

import com.shipitcon.domain.BenefitStatus;
import com.shipitcon.team.Organiser;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** One thing a sponsor gets for their money (logo on the website, a stand, four tickets), tracked until delivered. */
@Entity
@Getter
@Setter
public class SponsorBenefit implements EventScoped, Owned, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    /** Loaded with the row: lists show the sponsor's name, outside a transaction. */
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    private Sponsor sponsor;

    @NotBlank
    @Size(max = 300)
    private String what;

    @NotNull
    @Enumerated(EnumType.STRING)
    private BenefitStatus status = BenefitStatus.TO_DO;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dueOn;

    @ManyToOne(fetch = FetchType.EAGER)
    private Organiser owner;

    @Size(max = 2000)
    private String notes;

    public boolean isSettled() {
        return status.settled();
    }

    /** Owed: the sponsor has said yes and it isn't delivered or dropped. A prospect's package isn't owed yet. */
    public boolean isOwed() {
        return !isSettled() && sponsor != null && sponsor.getStatus().committed();
    }

    public boolean isLate(LocalDate today) {
        return isOwed() && dueOn != null && dueOn.isBefore(today);
    }

    @Override
    public String describe() {
        return "“" + what + "” for " + (sponsor == null ? "a sponsor" : sponsor.getName());
    }
}
