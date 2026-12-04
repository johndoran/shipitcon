package com.shipitcon.domain;

/** What a slot on the schedule is. */
public enum SlotKind implements Labelled {
    TALK("Talk"),
    KEYNOTE("Keynote"),
    PANEL("Panel"),
    BREAK("Break & food"),
    REGISTRATION("Doors & registration"),
    OTHER("Other");

    private final String label;

    SlotKind(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
