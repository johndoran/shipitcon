package com.shipitcon.entity;

import com.shipitcon.domain.GuestRole;
import com.shipitcon.domain.Rsvp;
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

/** Someone on the speaker dinner's guest list. A guest added by "Add every confirmed speaker" is linked to the speaker. */
@Entity
@Getter
@Setter
public class DinnerGuest implements EventScoped, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    private GuestRole role = GuestRole.SPEAKER;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Rsvp rsvp = Rsvp.NOT_ASKED;

    /** Set when they're one of the event's speakers. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Speaker speaker;

    /** Vegetarian, coeliac, no alcohol… */
    @Size(max = 200)
    private String dietary;

    @Size(max = 2000)
    private String notes;

    @Override
    public String describe() {
        return "the speaker dinner guest " + name;
    }
}
