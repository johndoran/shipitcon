package com.shipitcon.service;

import com.shipitcon.domain.Rsvp;
import com.shipitcon.entity.DinnerGuest;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.SpeakerDinner;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The speaker dinner's guest list, added up. Pure.
 * <ul>
 * <li>Coming / waiting / not coming / not asked: guests by their answer.</li>
 * <li>Dietary needs: of guests coming or still waiting to hear, since the restaurant wants them before every answer is in.</li>
 * <li>Over the booking: more coming than the table is booked for (only when a number is set).</li>
 * <li>Speakers not on the list: confirmed speakers with no guest row, matched by the link to the speaker, else by name
 * (any case), so one typed in by hand isn't added twice.</li>
 * </ul>
 */
public record DinnerSummary(long coming, long waiting, long notComing, long notAsked, List<String> dietary,
                            boolean overBooking, List<Speaker> speakersNotOnList) {

    public static DinnerSummary of(SpeakerDinner dinner, Collection<DinnerGuest> guests, Collection<Speaker> speakers) {
        long coming = count(guests, Rsvp.YES);
        Set<Long> linked = guests.stream().map(DinnerGuest::getSpeaker).filter(Objects::nonNull)
                .map(Speaker::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> names = guests.stream().map(g -> key(g.getName())).collect(Collectors.toSet());
        return new DinnerSummary(
                coming,
                count(guests, Rsvp.INVITED),
                count(guests, Rsvp.NO),
                count(guests, Rsvp.NOT_ASKED),
                guests.stream()
                        .filter(g -> g.getRsvp() == Rsvp.YES || g.getRsvp() == Rsvp.INVITED)
                        .filter(g -> g.getDietary() != null && !g.getDietary().isBlank())
                        .map(g -> g.getName() + ": " + g.getDietary().trim())
                        .toList(),
                dinner != null && dinner.getTableFor() != null && coming > dinner.getTableFor(),
                speakers.stream()
                        .filter(Speaker::isConfirmed)
                        .filter(s -> !linked.contains(s.getId()) && !names.contains(key(s.getName())))
                        .toList());
    }

    public long total() {
        return coming + waiting + notComing + notAsked;
    }

    private static long count(Collection<DinnerGuest> guests, Rsvp rsvp) {
        return guests.stream().filter(g -> g.getRsvp() == rsvp).count();
    }

    private static String key(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }
}
