package com.shipitcon.entity;

import com.shipitcon.domain.PrizeStatus;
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
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A raffle prize: what it is, who's giving it, whether we have it yet, and who won it. */
@Entity
@Getter
@Setter
public class RafflePrize implements EventScoped, Owned, HasNotes, FollowsUp {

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
    private String prize;

    /** Who's giving it: a sponsor, a local business, us. */
    @Size(max = 200)
    private String donor;

    @NotNull
    @Enumerated(EnumType.STRING)
    private PrizeStatus status = PrizeStatus.TO_ASK;

    @Min(0)
    @Column(name = "prize_value", precision = 12, scale = 2)
    private BigDecimal value;


    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate followUpOn;

    @Size(max = 200)
    private String winner;

    @Size(max = 2000)
    private String notes;

    @Override
    public boolean isSettled() {
        return status.settled();
    }

    @Override
    public String describe() {
        return "the raffle prize “" + prize + "”";
    }
}
