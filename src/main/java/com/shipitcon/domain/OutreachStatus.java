package com.shipitcon.domain;

/** How far along asking a partner is. Agreed and declined are settled; the rest need chasing. */
public enum OutreachStatus implements Labelled {
    TO_ASK("To approach"),
    ASKED("Asked"),
    TALKING("In talks"),
    AGREED("Agreed"),
    DECLINED("Declined");

    private final String label;

    OutreachStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    /** Agreed or declined: nothing left to chase. */
    public boolean settled() {
        return this == AGREED || this == DECLINED;
    }
}
