package com.shipitcon.domain;

/** A sponsorship level, as on the ShipItCon 2026 rolling slides: Platinum, Gold, Community Partners, plus in-kind help. */
public enum SponsorTier implements Labelled {
    PLATINUM("Platinum"),
    GOLD("Gold"),
    COMMUNITY_PARTNER("Community partner"),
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
