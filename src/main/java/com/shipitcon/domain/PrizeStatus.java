package com.shipitcon.domain;

/** Where a raffle prize is, from an idea to in our hands. Received and declined are settled. */
public enum PrizeStatus implements Labelled {
    TO_ASK("To ask for"),
    ASKED("Asked"),
    PROMISED("Promised"),
    RECEIVED("In hand"),
    DECLINED("Declined");

    private final String label;

    PrizeStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    /** In hand or declined: nothing left to chase. */
    public boolean settled() {
        return this == RECEIVED || this == DECLINED;
    }

    /** Promised or in hand: we expect to have it on the day. */
    public boolean counted() {
        return this == PROMISED || this == RECEIVED;
    }
}
