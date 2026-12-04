package com.shipitcon.domain;

/** Which part of the conference something belongs to: tasks and lessons are filed by it. */
public enum Area implements Labelled {
    GENERAL("General"),
    VENUE("Venue & suppliers"),
    SPEAKERS("Speakers"),
    SCHEDULE("Schedule & tech"),
    BUDGET("Budget"),
    SPONSORS("Sponsors"),
    REGISTRATION("Registration & tickets"),
    SWAG("Swag"),
    MARKETING("Marketing"),
    CHARITY("Charity & partners"),
    RAFFLE("Raffle");

    private final String label;

    Area(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
