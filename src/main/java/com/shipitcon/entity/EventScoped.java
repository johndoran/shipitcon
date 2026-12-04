package com.shipitcon.entity;

/** A row that belongs to one edition of the conference. */
public interface EventScoped {
    Long getId();

    Event getEvent();

    void setEvent(Event event);
}
