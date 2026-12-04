package com.shipitcon.domain;

/** Where a speaker is, from an idea to confirmed. */
public enum SpeakerStatus implements Labelled {
    PROSPECT("Idea"),
    INVITED("Invited"),
    SUBMITTED("Submitted a talk"),
    SHORTLISTED("Shortlisted"),
    CONFIRMED("Confirmed"),
    DECLINED("Declined");

    private final String label;

    SpeakerStatus(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
