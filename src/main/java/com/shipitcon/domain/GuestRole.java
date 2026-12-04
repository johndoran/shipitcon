package com.shipitcon.domain;

/** Why someone is at the speaker dinner. */
public enum GuestRole implements Labelled {
    SPEAKER("Speaker"),
    PLUS_ONE("Plus one"),
    ORGANISER("Organiser"),
    SPONSOR("Sponsor"),
    OTHER("Other");

    private final String label;

    GuestRole(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
