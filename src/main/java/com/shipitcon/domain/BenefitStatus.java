package com.shipitcon.domain;

/** Where one sponsor benefit stands. Delivered and not needed are both settled: nothing more to do. */
public enum BenefitStatus implements Labelled {
    TO_DO("To do"),
    IN_PROGRESS("In progress"),
    DELIVERED("Delivered"),
    NOT_NEEDED("Not needed");

    private final String label;

    BenefitStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }

    public boolean settled() {
        return this == DELIVERED || this == NOT_NEEDED;
    }
}
