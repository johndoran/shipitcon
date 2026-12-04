package com.shipitcon.domain;

/** What a venue or supplier is for. */
public enum SupplierCategory implements Labelled {
    VENUE("Main venue"),
    DINNER_VENUE("Speaker dinner"),
    AFTER_PARTY("After party"),
    AV("AV & tech"),
    CATERING("Catering"),
    PHOTOGRAPHY("Photo & video"),
    PRINTING("Printing & badges"),
    SWAG("Swag & merch"),
    OTHER("Other");

    private final String label;

    SupplierCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
