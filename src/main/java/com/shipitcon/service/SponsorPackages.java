package com.shipitcon.service;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.PackageBenefit;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The standard packages: what each level gets, and what each named sponsorship adds on top, with how many days before
 * the event each is due. They're edited on the Sponsor packages page ({@code package_benefit}); {@link #STARTING}
 * is what changeset 007 put there, from the ShipItCon 2026 rolling slides' levels. Added to a sponsor, each benefit
 * becomes an editable {@code sponsor_benefit} row, so changing a package later never changes what a sponsor was sold.
 * Adding a package is idempotent, matched by what (any case), so it can be pressed again after a change. Pure.
 */
public record SponsorPackages(Map<SponsorTier, List<Benefit>> levels, Map<NamedSponsorship, List<Benefit>> named) {

    public record Benefit(String what, int daysBefore) {
    }

    private static final Benefit WEBSITE = new Benefit("Logo on the website", 60);
    private static final Benefit SOCIAL = new Benefit("Thank-you post on social media", 30);
    private static final Benefit ROLLING = new Benefit("Logo on the rolling slides between talks", 7);
    private static final Benefit STAND = new Benefit("A stand at the event", 14);
    private static final Benefit OPENING = new Benefit("Thanked by name in the opening and closing", 0);
    private static final Benefit SPOTLIGHT = new Benefit("A Community Spotlight slide", 7);

    /** What changeset 007 seeded; {@code AppTest} pins that the two agree. */
    public static final SponsorPackages STARTING = new SponsorPackages(
            Map.of(SponsorTier.PLATINUM, List.of(WEBSITE, SOCIAL, STAND, new Benefit("4 free tickets", 21), ROLLING, OPENING),
                    SponsorTier.GOLD, List.of(WEBSITE, SOCIAL, new Benefit("2 free tickets", 21), ROLLING, OPENING),
                    SponsorTier.COMMUNITY_PARTNER, List.of(WEBSITE, ROLLING, SPOTLIGHT),
                    SponsorTier.IN_KIND, List.of(WEBSITE, ROLLING)),
            Map.of(NamedSponsorship.AFTER_PARTY, List.of(new Benefit("Named on the after-party slide", 7),
                            new Benefit("Thanked on stage when the after party is announced", 0)),
                    NamedSponsorship.LUNCH_AND_LEARN, List.of(new Benefit("Lunch and Learn at their stand over lunch", 14),
                            new Benefit("Their own Lunch and Learn slide", 7)),
                    NamedSponsorship.COMMUNITY_AWARDS, List.of(new Benefit("Named on the Community Champion Awards slide", 7),
                            new Benefit("On stage to present the Community Champion Awards", 0)),
                    NamedSponsorship.HOSPITALITY, List.of(new Benefit("Their own Hospitality Sponsor slide", 7)),
                    NamedSponsorship.FINANCIAL_ASSISTANCE, List.of(new Benefit("Their own Financial Assistance Sponsor slide", 7))));

    /** From the stored lines, in their order. A line with neither a level nor a named sponsorship is ignored. */
    public static SponsorPackages of(Collection<PackageBenefit> lines) {
        Map<SponsorTier, List<Benefit>> levels = new EnumMap<>(SponsorTier.class);
        Map<NamedSponsorship, List<Benefit>> named = new EnumMap<>(NamedSponsorship.class);
        for (PackageBenefit line : lines) {
            Benefit b = new Benefit(line.getWhat(), line.getDaysBefore() == null ? 0 : line.getDaysBefore());
            if (line.getTier() != null) {
                levels.computeIfAbsent(line.getTier(), t -> new ArrayList<>()).add(b);
            } else if (line.getNamedSponsorship() != null) {
                named.computeIfAbsent(line.getNamedSponsorship(), n -> new ArrayList<>()).add(b);
            }
        }
        return new SponsorPackages(levels, named);
    }

    public List<Benefit> standard(SponsorTier tier) {
        return levels.getOrDefault(tier, List.of());
    }

    public List<Benefit> named(NamedSponsorship sponsorship) {
        return sponsorship == null ? List.of() : named.getOrDefault(sponsorship, List.of());
    }

    /** The sponsor's level's package, then their named sponsorship's. */
    public List<Benefit> packageFor(Sponsor sponsor) {
        return Stream.concat(standard(sponsor.getTier()).stream(), named(sponsor.getNamedSponsorship()).stream()).toList();
    }

    /** New rows for the package's benefits this sponsor doesn't have yet, due counted back from the event's first day. */
    public List<SponsorBenefit> missing(Sponsor sponsor, Collection<SponsorBenefit> existing) {
        Set<String> have = existing.stream().map(b -> key(b.getWhat())).collect(Collectors.toSet());
        Set<String> adding = new java.util.HashSet<>();
        return packageFor(sponsor).stream()
                .filter(b -> !have.contains(key(b.what())) && adding.add(key(b.what())))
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
    public List<String> allBenefits() {
        Set<String> rows = new LinkedHashSet<>();
        Arrays.stream(SponsorTier.values()).flatMap(t -> standard(t).stream())
                .forEach(b -> rows.add(isTickets(b) ? "Free tickets" : b.what()));
        return List.copyOf(rows);
    }

    /** What this level gets of {@code allBenefits()}: "✓", a ticket count, or blank. */
    public String cell(SponsorTier tier, String benefit) {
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

    public List<TableRow> table() {
        return allBenefits().stream()
                .map(b -> new TableRow(b, Arrays.stream(SponsorTier.values()).map(t -> cell(t, b)).toList()))
                .toList();
    }

    /** One named sponsorship and what it adds. */
    public record NamedRow(NamedSponsorship sponsorship, List<String> adds) {
    }

    public List<NamedRow> namedTable() {
        return Arrays.stream(NamedSponsorship.values())
                .map(n -> new NamedRow(n, named(n).stream().map(Benefit::what).toList()))
                .toList();
    }

    private static boolean isTickets(Benefit b) {
        return b.what().trim().matches("(?i)\\d+ free tickets?");
    }

    private static String key(String what) {
        return what == null ? "" : what.trim().toLowerCase(Locale.ROOT);
    }
}
