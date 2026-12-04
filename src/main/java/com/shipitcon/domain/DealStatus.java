package com.shipitcon.domain;

/** How far along a venue or supplier is, from shortlisted to booked. */
public enum DealStatus implements Labelled {
    SHORTLIST("Shortlisted"),
    CONTACTED("Contacted"),
    QUOTED("Quote in"),
    BOOKED("Booked"),
    PASSED("Ruled out");

    private final String label;

    DealStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
