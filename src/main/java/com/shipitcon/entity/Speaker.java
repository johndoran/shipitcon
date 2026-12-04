package com.shipitcon.entity;

import com.shipitcon.domain.SpeakerStatus;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** A speaker, from an idea on a list through confirmed, travelled, on stage and thanked. */
@Entity
@Getter
@Setter
public class Speaker implements EventScoped, Owned, HasNotes {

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

    @Email
    @Size(max = 200)
    private String email;

    /** On the day's contact list (a 2022 lesson: have every speaker's number ahead of time). */
    @Size(max = 50)
    private String phone;

    @Size(max = 200)
    private String company;

    @Size(max = 300)
    private String talkTitle;

    @Size(max = 4000)
    private String talkAbstract;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SpeakerStatus status = SpeakerStatus.PROSPECT;

    private boolean travelNeeded;
    private boolean travelBooked;
    private boolean hotelBooked;

    /** When they arrive: the whole day, or an hour before their talk. */
    @Size(max = 300)
    private String arrival;

    private boolean thankYouSent;

    @Size(max = 2000)
    private String notes;

    public boolean isConfirmed() {
        return status == SpeakerStatus.CONFIRMED;
    }

    /** Confirmed and travelling, with the flight or hotel still to book. */
    public boolean isTravelOutstanding() {
        return isConfirmed() && travelNeeded && !(travelBooked && hotelBooked);
    }

    @Override
    public String describe() {
        return "speaker " + name;
    }
}
