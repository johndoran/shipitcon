package com.shipitcon.domain;

/** A dinner guest's answer: not asked yet, invited and waiting, coming, or not. */
public enum Rsvp implements Labelled {
    NOT_ASKED("Not asked yet"),
    INVITED("Waiting to hear"),
    YES("Coming"),
    NO("Not coming");

    private final String label;

    Rsvp(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
