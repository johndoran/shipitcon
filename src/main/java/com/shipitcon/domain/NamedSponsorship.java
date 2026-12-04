package com.shipitcon.domain;

/**
 * Something a sponsor's name goes on, on top of their level, each with its own slide in the 2026 rolling slides.
 * A sponsor has at most one; none is null.
 */
public enum NamedSponsorship implements Labelled {
    AFTER_PARTY("After party"),
    LUNCH_AND_LEARN("Lunch and Learn"),
    COMMUNITY_AWARDS("Community Champion Awards"),
    HOSPITALITY("Hospitality"),
    FINANCIAL_ASSISTANCE("Financial assistance");

    private final String label;

    NamedSponsorship(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
