package com.shipitcon.domain;

/** Where a sponsor is. Agreed, invoiced and paid money counts as income; earlier stages are pipeline only. */
public enum SponsorStatus implements Labelled {
    PROSPECT("Prospect", false),
    CONTACTED("Contacted", false),
    AGREED("Agreed", true),
    INVOICED("Invoiced", true),
    PAID("Paid", true),
    DECLINED("Declined", false);

    private final String label;
    private final boolean committed;

    SponsorStatus(String label, boolean committed) {
        this.label = label;
        this.committed = committed;
    }

    @Override
    public String label() {
        return label;
    }

    /** True when the sponsor has said yes, so the money counts towards the budget. */
    public boolean committed() {
        return committed;
    }

    /** Still being worked on: money that might come, shown apart from income. */
    public boolean inPipeline() {
        return this == PROSPECT || this == CONTACTED;
    }
}
