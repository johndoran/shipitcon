package com.shipitcon.domain;

/** A sponsorship package. */
public enum SponsorTier implements Labelled {
    HEADLINE("Headline"),
    GOLD("Gold"),
    SILVER("Silver"),
    BRONZE("Bronze"),
    IN_KIND("In kind");

    private final String label;

    SponsorTier(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
