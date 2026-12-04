package com.shipitcon.domain;

/** Who a partner is: the charity we raise money for, a community group, media, or anyone else. */
public enum PartnerKind implements Labelled {
    CHARITY("Charity"),
    COMMUNITY("Community group"),
    MEDIA("Media"),
    OTHER("Other");

    private final String label;

    PartnerKind(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
