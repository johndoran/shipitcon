package com.shipitcon.team;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.Setter;

/** Someone who runs ShipItCon and can sign in. Only a bcrypt hash of the password is kept. */
@Entity
@Getter
@Setter
public class Organiser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String username;

    private String displayName;

    private String passwordHash;

    /** Where reminders go. Optional. */
    private String email;
}
