package com.shipitcon.domain;

/** What happened to a lesson. */
public enum LessonStatus implements Labelled {
    OPEN("To act on"),
    APPLIED("Done"),
    DROPPED("Not doing");

    private final String label;

    LessonStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
