package com.shipitcon.inbox;

import com.shipitcon.entity.Event;
import com.shipitcon.team.Organiser;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** One line in someone's inbox: they were given something, or tagged in it. Times are Dublin time. */
@Entity
@Getter
@Setter
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Organiser recipient;

    @ManyToOne(fetch = FetchType.LAZY)
    private Event event;

    /** Who did it, as their name was then. */
    private String byName;

    private String message;

    /** A path in the app, always starting with "/". */
    private String link;

    private LocalDateTime createdAt;

    private LocalDateTime readAt;

    public boolean isUnread() {
        return readAt == null;
    }
}
