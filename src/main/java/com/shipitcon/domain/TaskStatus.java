package com.shipitcon.domain;

/** Where a task is. */
public enum TaskStatus implements Labelled {
    TODO("To do"),
    DOING("In progress"),
    DONE("Done");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
