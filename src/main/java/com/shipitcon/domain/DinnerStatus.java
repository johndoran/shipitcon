package com.shipitcon.domain;

/** Where booking the speaker dinner stands. */
public enum DinnerStatus implements Labelled {
    NOT_BOOKED("Not booked"),
    BOOKED("Booked"),
    NUMBERS_CONFIRMED("Numbers confirmed");

    private final String label;

    DinnerStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
