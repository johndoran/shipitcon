package com.shipitcon.entity;

/** A row that belongs to one event (one ShipItCon in one city). */
public interface EventScoped {
    Long getId();

    Event getEvent();

    void setEvent(Event event);

    /** What it is, in a few words, for an inbox line: "the task “Book the venue”". */
    String describe();
}
