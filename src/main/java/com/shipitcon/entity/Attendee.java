package com.shipitcon.entity;

import com.shipitcon.domain.TicketType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Someone coming: a ticket holder, speaker, sponsor, volunteer or organiser. */
@Entity
@Getter
@Setter
public class Attendee implements EventScoped, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    @NotBlank
    @Size(max = 200)
    private String name;

    @Email
    @Size(max = 200)
    private String email;

    @Size(max = 200)
    private String company;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TicketType ticketType = TicketType.PAID;

    @Size(max = 10)
    private String tshirtSize;

    /** False after the badges went to print: their card is written by hand before the day. */
    private boolean badgePrinted;

    private boolean checkedIn;

    @Size(max = 1000)
    private String notes;

    @Override
    public String describe() {
        return "attendee " + name;
    }
}
