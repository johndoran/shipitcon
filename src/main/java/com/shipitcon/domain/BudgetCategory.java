package com.shipitcon.domain;

/** What a cost is for. */
public enum BudgetCategory implements Labelled {
    VENUE("Venue"),
    CATERING("Catering"),
    AV("AV & tech"),
    SPEAKERS("Speaker travel & hotels"),
    SPEAKER_DINNER("Speaker dinner"),
    AFTER_PARTY("After party"),
    SWAG("Swag"),
    PRINTING("Printing & badges"),
    PHOTOGRAPHY("Photo & video"),
    MARKETING("Marketing"),
    OTHER("Other");

    private final String label;

    BudgetCategory(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
