package com.shipitcon.service;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The standard package for each level, and for each named sponsorship on top: what a sponsor gets, and how many days
 * before the event it has to be done by. The levels and named sponsorships are the ones on the ShipItCon 2026 rolling
 * slides; what each level gets beyond its slides is a starting point, not a contract. Once added to a sponsor, each
 * benefit is a row to edit, drop or add to. Adding a package is idempotent, matched by what (any case), so it can be
 * pressed again after a level or named sponsorship changes.
 */
public final class SponsorPackages {

    public record Benefit(String what, int daysBefore) {
    }

    private static final Benefit WEBSITE = new Benefit("Logo on the website", 60);
    private static final Benefit SOCIAL = new Benefit("Thank-you post on social media", 30);
    private static final Benefit ROLLING = new Benefit("Logo on the rolling slides between talks", 7);
    private static final Benefit STAND = new Benefit("A stand at the event", 14);
    private static final Benefit OPENING = new Benefit("Thanked by name in the opening and closing", 0);
    private static final Benefit SPOTLIGHT = new Benefit("A Community Spotlight slide", 7);

    private static Benefit tickets(int n) {
        return new Benefit(n + (n == 1 ? " free ticket" : " free tickets"), 21);
    }

    /** Most valuable first. Platinum gets all Gold does, and Gold all In kind does; a Community partner gets the Spotlight slide instead of tickets. */
    public static final Map<SponsorTier, List<Benefit>> STANDARD = Map.of(
            SponsorTier.PLATINUM, List.of(WEBSITE, SOCIAL, STAND, tickets(4), ROLLING, OPENING),
            SponsorTier.GOLD, List.of(WEBSITE, SOCIAL, tickets(2), ROLLING, OPENING),
            SponsorTier.COMMUNITY_PARTNER, List.of(WEBSITE, ROLLING, SPOTLIGHT),
            SponsorTier.IN_KIND, List.of(WEBSITE, ROLLING));

    /** What a named sponsorship adds: each had its own slide in 2026. */
    public static final Map<NamedSponsorship, List<Benefit>> NAMED = Map.of(
            NamedSponsorship.AFTER_PARTY, List.of(new Benefit("Named on the after-party slide", 7),
                    new Benefit("Thanked on stage when the after party is announced", 0)),
            NamedSponsorship.LUNCH_AND_LEARN, List.of(new Benefit("Lunch and Learn at their stand over lunch", 14),
                    new Benefit("Their own Lunch and Learn slide", 7)),
            NamedSponsorship.COMMUNITY_AWARDS, List.of(new Benefit("Named on the Community Champion Awards slide", 7),
                    new Benefit("On stage to present the Community Champion Awards", 0)),
            NamedSponsorship.HOSPITALITY, List.of(new Benefit("Their own Hospitality Sponsor slide", 7)),
            NamedSponsorship.FINANCIAL_ASSISTANCE, List.of(new Benefit("Their own Financial Assistance Sponsor slide", 7)));

    private SponsorPackages() {
    }

    public static List<Benefit> standard(SponsorTier tier) {
        return STANDARD.getOrDefault(tier, List.of());
    }

    public static List<Benefit> named(NamedSponsorship named) {
        return named == null ? List.of() : NAMED.getOrDefault(named, List.of());
    }

    /** The sponsor's level's package, then their named sponsorship's. */
    public static List<Benefit> packageFor(Sponsor sponsor) {
        return Stream.concat(standard(sponsor.getTier()).stream(), named(sponsor.getNamedSponsorship()).stream()).toList();
    }

    /** New rows for the package's benefits this sponsor doesn't have yet, due counted back from the event's first day. */
    public static List<SponsorBenefit> missing(Sponsor sponsor, Collection<SponsorBenefit> existing) {
        Set<String> have = existing.stream().map(b -> key(b.getWhat())).collect(Collectors.toSet());
        return packageFor(sponsor).stream()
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

    /** Every benefit any level gets, in level order, with every ticket count as one "Free tickets" row. */
    public static List<String> allBenefits() {
        Set<String> rows = new LinkedHashSet<>();
        Arrays.stream(SponsorTier.values()).flatMap(t -> standard(t).stream())
                .forEach(b -> rows.add(isTickets(b) ? "Free tickets" : b.what()));
        return List.copyOf(rows);
    }

    /** What this level gets of {@code allBenefits()}: "✓", a ticket count, or blank. */
    public static String cell(SponsorTier tier, String benefit) {
        for (Benefit b : standard(tier)) {
            if ("Free tickets".equals(benefit) && isTickets(b)) {
                return b.what().split(" ")[0];
            }
            if (b.what().equals(benefit)) {
                return "✓";
            }
        }
        return "";
    }

    /** One row of "what each level gets": a benefit and, per level in {@link SponsorTier} order, its cell. */
    public record TableRow(String benefit, List<String> cells) {
    }

    public static List<TableRow> table() {
        return allBenefits().stream()
                .map(b -> new TableRow(b, Arrays.stream(SponsorTier.values()).map(t -> cell(t, b)).toList()))
                .toList();
    }

    /** One named sponsorship and what it adds. */
    public record NamedRow(NamedSponsorship sponsorship, List<String> adds) {
    }

    public static List<NamedRow> namedTable() {
        return Arrays.stream(NamedSponsorship.values())
                .map(n -> new NamedRow(n, named(n).stream().map(Benefit::what).toList()))
                .toList();
    }

    private static boolean isTickets(Benefit b) {
        return b.what().matches("\\d+ free tickets?");
    }

    private static String key(String what) {
        return what == null ? "" : what.trim().toLowerCase(Locale.ROOT);
    }
}
