package com.shipitcon.entity;

import java.time.LocalDate;

/** Something we're asking someone for, with a date to chase it by: a partner or a raffle prize. */
public interface FollowsUp {

    LocalDate getFollowUpOn();

    /** Agreed, received or declined: no more chasing. */
    boolean isSettled();

    /** Still being asked for and its follow-up date has come. */
    default boolean isDueForChase(LocalDate today) {
        return !isSettled() && getFollowUpOn() != null && !getFollowUpOn().isAfter(today);
    }
}
