package com.shipitcon.service;

import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The standard package for each tier: what a sponsor gets, and how many days before the event it has to be done by.
 * A starting point, not a contract: once added to a sponsor, each benefit is a row to edit, drop or add to.
 * Adding a package is idempotent, matched by what (any case), so it can be pressed again after a tier change.
 */
public final class SponsorPackages {

    public record Benefit(String what, int daysBefore) {
    }

    private static final Benefit WEBSITE = new Benefit("Logo on the website", 60);
    private static final Benefit SOCIAL = new Benefit("Thank-you post on social media", 30);
    private static final Benefit SLIDES = new Benefit("Logo on the holding and thank-you slides", 7);
    private static final Benefit BADGES = new Benefit("Logo on badges and lanyards", 21);
    private static final Benefit STAND = new Benefit("Stand in the foyer", 14);
    private static final Benefit OPENING = new Benefit("Thanked by name in the opening and closing", 0);
    private static final Benefit TALK = new Benefit("A five-minute slot on stage", 30);
    private static final Benefit RAFFLE = new Benefit("Their prize drawn first in the raffle", 7);
    private static final Benefit SWAG = new Benefit("Their merch in the attendee bags", 14);

    private static Benefit tickets(int n) {
        return new Benefit(n + (n == 1 ? " free ticket" : " free tickets"), 21);
    }

    /** Most valuable first. */
    public static final Map<SponsorTier, List<Benefit>> STANDARD = Map.of(
            SponsorTier.HEADLINE, List.of(WEBSITE, SOCIAL, TALK, BADGES, STAND, SWAG, tickets(6), SLIDES, RAFFLE, OPENING),
            SponsorTier.GOLD, List.of(WEBSITE, SOCIAL, STAND, SWAG, tickets(4), SLIDES, OPENING),
            SponsorTier.SILVER, List.of(WEBSITE, SOCIAL, tickets(2), SLIDES),
            SponsorTier.BRONZE, List.of(WEBSITE, tickets(1), SLIDES),
            SponsorTier.IN_KIND, List.of(WEBSITE, SLIDES));

    private SponsorPackages() {
    }

    public static List<Benefit> standard(SponsorTier tier) {
        return STANDARD.getOrDefault(tier, List.of());
    }

    /** New rows for the tier's benefits this sponsor doesn't have yet, due counted back from the event's first day. */
    public static List<SponsorBenefit> missing(Sponsor sponsor, Collection<SponsorBenefit> existing) {
        Set<String> have = existing.stream().map(b -> key(b.getWhat())).collect(Collectors.toSet());
        return standard(sponsor.getTier()).stream()
                .filter(b -> !have.contains(key(b.what())))
                .map(b -> {
                    SponsorBenefit row = new SponsorBenefit();
                    row.setEvent(sponsor.getEvent());
                    row.setSponsor(sponsor);
                    row.setWhat(b.what());
                    row.setDueOn(sponsor.getEvent().getStartsOn().minusDays(b.daysBefore()));
                    row.setOwner(sponsor.getOwner());
                    return row;
                })
                .toList();
    }

    /** Every benefit any tier gets, for the "what each tier gets" table, in the order of the richest package. */
    public static List<String> allBenefits() {
        return STANDARD.get(SponsorTier.HEADLINE).stream().map(Benefit::what)
                .map(w -> w.endsWith("free tickets") ? "Free tickets" : w).toList();
    }

    /** What this tier gets of {@code allBenefits()}: "✓", a ticket count, or blank. */
    public static String cell(SponsorTier tier, String benefit) {
        for (Benefit b : standard(tier)) {
            if ("Free tickets".equals(benefit) && b.what().matches("\\d+ free tickets?")) {
                return b.what().split(" ")[0];
            }
            if (b.what().equals(benefit)) {
                return "✓";
            }
        }
        return "";
    }

    /** One row of "what each tier gets": a benefit and, per tier in {@link SponsorTier} order, its cell. */
    public record TableRow(String benefit, List<String> cells) {
    }

    public static List<TableRow> table() {
        return allBenefits().stream()
                .map(b -> new TableRow(b, Arrays.stream(SponsorTier.values()).map(t -> cell(t, b)).toList()))
                .toList();
    }

    private static String key(String what) {
        return what == null ? "" : what.trim().toLowerCase(Locale.ROOT);
    }
}
