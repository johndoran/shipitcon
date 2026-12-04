package com.shipitcon.domain;

/** How someone is coming. */
public enum TicketType implements Labelled {
    PAID("Paid"),
    SPEAKER("Speaker"),
    SPONSOR("Sponsor"),
    VOLUNTEER("Volunteer"),
    STAFF("Organiser"),
    COMPLIMENTARY("Complimentary");

    private final String label;

    TicketType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
