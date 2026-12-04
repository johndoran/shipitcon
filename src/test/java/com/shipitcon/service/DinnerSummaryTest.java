package com.shipitcon.service;

import com.shipitcon.domain.Rsvp;
import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.entity.DinnerGuest;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.SpeakerDinner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DinnerSummaryTest {

    static DinnerGuest guest(String name, Rsvp rsvp, String dietary) {
        DinnerGuest g = new DinnerGuest();
        g.setName(name);
        g.setRsvp(rsvp);
        g.setDietary(dietary);
        return g;
    }

    static Speaker speaker(long id, String name, SpeakerStatus status) {
        Speaker s = new Speaker();
        s.setId(id);
        s.setName(name);
        s.setStatus(status);
        return s;
    }

    static SpeakerDinner tableFor(Integer seats) {
        SpeakerDinner d = new SpeakerDinner();
        d.setTableFor(seats);
        return d;
    }

    @Test
    void guestsAreCountedByTheirAnswer() {
        DinnerSummary s = DinnerSummary.of(null, List.of(
                guest("A", Rsvp.YES, null), guest("B", Rsvp.YES, null), guest("C", Rsvp.INVITED, null),
                guest("D", Rsvp.NO, null), guest("E", Rsvp.NOT_ASKED, null)), List.of());
        assertThat(List.of(s.coming(), s.waiting(), s.notComing(), s.notAsked(), s.total())).containsExactly(2L, 1L, 1L, 1L, 5L);
    }

    @Test
    void dietaryNeedsAreForThoseComingOrStillToAnswer() {
        DinnerSummary s = DinnerSummary.of(null, List.of(
                guest("Ada", Rsvp.YES, " Vegetarian "), guest("Ben", Rsvp.INVITED, "Coeliac"),
                guest("Cara", Rsvp.NO, "Vegan"), guest("Dev", Rsvp.NOT_ASKED, "Nuts"), guest("Eve", Rsvp.YES, "  ")),
                List.of());
        assertThat(s.dietary()).containsExactly("Ada: Vegetarian", "Ben: Coeliac");
    }

    @Test
    void overTheBookingOnlyWhenMoreAreComingThanBooked() {
        List<DinnerGuest> two = List.of(guest("A", Rsvp.YES, null), guest("B", Rsvp.YES, null), guest("C", Rsvp.INVITED, null));
        assertThat(DinnerSummary.of(tableFor(1), two, List.of()).overBooking()).isTrue();
        assertThat(DinnerSummary.of(tableFor(2), two, List.of()).overBooking()).as("exactly full is fine").isFalse();
        assertThat(DinnerSummary.of(tableFor(null), two, List.of()).overBooking()).isFalse();
        assertThat(DinnerSummary.of(null, two, List.of()).overBooking()).isFalse();
    }

    @Test
    void confirmedSpeakersNotOnTheListByLinkOrName() {
        Speaker ada = speaker(1, "Ada Byrne", SpeakerStatus.CONFIRMED);
        Speaker ben = speaker(2, "Ben Okafor", SpeakerStatus.CONFIRMED);
        Speaker cara = speaker(3, "Cara Nolan", SpeakerStatus.CONFIRMED);
        Speaker dev = speaker(4, "Dev Patel", SpeakerStatus.INVITED);
        DinnerGuest linked = guest("Ada B.", Rsvp.YES, null);
        linked.setSpeaker(ada);
        DinnerGuest typed = guest("  ben okafor ", Rsvp.NO, null);

        DinnerSummary s = DinnerSummary.of(null, List.of(linked, typed), List.of(ada, ben, cara, dev));
        assertThat(s.speakersNotOnList()).extracting(Speaker::getName).containsExactly("Cara Nolan");
    }
}
