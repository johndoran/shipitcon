package com.shipitcon.service;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.PackageBenefit;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;
import com.shipitcon.team.Organiser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class SponsorPackagesTest {

    static final SponsorPackages P = SponsorPackages.STARTING;
    static final LocalDate DAY = LocalDate.of(2027, 9, 3);

    static Sponsor sponsor(SponsorTier tier, SponsorStatus status) {
        Event e = new Event();
        e.setStartsOn(DAY);
        Sponsor s = new Sponsor();
        s.setEvent(e);
        s.setName("Example Cloud");
        s.setTier(tier);
        s.setStatus(status);
        return s;
    }

    private static Set<String> kinds(SponsorTier tier) {
        return P.allBenefits().stream().filter(b -> !P.cell(tier, b).isEmpty()).collect(Collectors.toSet());
    }

    @ParameterizedTest
    @EnumSource(SponsorTier.class)
    void everyTierGetsItsLogoOnTheWebsiteAndSlides(SponsorTier tier) {
        assertThat(kinds(tier)).contains("Logo on the website", "Logo on the rolling slides between talks");
    }

    @ParameterizedTest
    @CsvSource({"PLATINUM,GOLD", "GOLD,IN_KIND", "COMMUNITY_PARTNER,IN_KIND"})
    void aRicherTierGetsEverythingThePoorerOneDoes(SponsorTier richer, SponsorTier poorer) {
        assertThat(kinds(richer)).containsAll(kinds(poorer));
    }

    @ParameterizedTest
    @CsvSource({"PLATINUM,4", "GOLD,2", "COMMUNITY_PARTNER,''", "IN_KIND,''"})
    void ticketsGoDownTheTiers(SponsorTier tier, String tickets) {
        assertThat(P.cell(tier, "Free tickets")).isEqualTo(tickets == null ? "" : tickets);
    }

    @Test
    void thePackageIsDatedBackFromTheEventAndGivenToWhoeverIsOnTheSponsor() {
        Sponsor s = sponsor(SponsorTier.GOLD, SponsorStatus.AGREED);
        Organiser tom = new Organiser();
        s.setOwner(tom);
        List<SponsorBenefit> rows = P.missing(s, List.of());

        assertThat(rows).extracting(SponsorBenefit::getWhat)
                .containsExactly("Logo on the website", "Thank-you post on social media", "2 free tickets",
                        "Logo on the rolling slides between talks", "Thanked by name in the opening and closing");
        assertThat(rows.get(0).getDueOn()).isEqualTo(DAY.minusDays(60));
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.getSponsor()).isSameAs(s);
            assertThat(r.getOwner()).isSameAs(tom);
        });
    }

    @Test
    void addingItAgainOnlyAddsWhatsMissingMatchedInAnyCase() {
        Sponsor s = sponsor(SponsorTier.COMMUNITY_PARTNER, SponsorStatus.AGREED);
        SponsorBenefit had = new SponsorBenefit();
        had.setWhat("  LOGO ON THE WEBSITE ");
        assertThat(P.missing(s, List.of(had))).extracting(SponsorBenefit::getWhat)
                .containsExactly("Logo on the rolling slides between talks", "A Community Spotlight slide");
    }

    @Test
    void theTableHasACellPerTier() {
        assertThat(P.table()).allSatisfy(r -> assertThat(r.cells()).hasSize(SponsorTier.values().length));
        assertThat(P.table().get(0).cells()).containsOnly("✓");
    }

    @ParameterizedTest
    @EnumSource(NamedSponsorship.class)
    void everyNamedSponsorshipAddsItsOwnSlideOnTopOfTheLevel(NamedSponsorship named) {
        Sponsor s = sponsor(SponsorTier.GOLD, SponsorStatus.AGREED);
        s.setNamedSponsorship(named);
        List<String> what = P.missing(s, List.of()).stream().map(SponsorBenefit::getWhat).toList();

        assertThat(what).startsWith(P.standard(SponsorTier.GOLD).stream().map(SponsorPackages.Benefit::what)
                .toArray(String[]::new));
        assertThat(what).anyMatch(w -> w.toLowerCase().contains("slide") && !w.equals("Logo on the rolling slides between talks"));
        assertThat(what).hasSize(P.standard(SponsorTier.GOLD).size() + P.named(named).size());
    }

    @Test
    void noNamedSponsorshipAddsNothing() {
        assertThat(P.named(null)).isEmpty();
        assertThat(P.namedTable()).hasSize(NamedSponsorship.values().length)
                .allSatisfy(r -> assertThat(r.adds()).isNotEmpty());
    }

    @Test
    void lunchAndLearnIsAStandOverLunchDueTwoWeeksOut() {
        Sponsor s = sponsor(SponsorTier.PLATINUM, SponsorStatus.PAID);
        s.setNamedSponsorship(NamedSponsorship.LUNCH_AND_LEARN);
        assertThat(P.missing(s, List.of()))
                .filteredOn(b -> b.getWhat().equals("Lunch and Learn at their stand over lunch"))
                .singleElement().extracting(SponsorBenefit::getDueOn).isEqualTo(DAY.minusDays(14));
    }

    @Test
    void storedLinesMakeThePackagesInTheirOrderAndALineWithNeitherIsIgnored() {
        PackageBenefit gold1 = line(SponsorTier.GOLD, null, "Logo on the lanyard", 30);
        PackageBenefit party = line(null, NamedSponsorship.AFTER_PARTY, "First drink on them", 0);
        PackageBenefit gold2 = line(SponsorTier.GOLD, null, "3 free tickets", 21);
        PackageBenefit orphan = line(null, null, "Nobody's", 1);
        SponsorPackages p = SponsorPackages.of(List.of(gold1, party, gold2, orphan));

        assertThat(p.standard(SponsorTier.GOLD)).extracting(SponsorPackages.Benefit::what)
                .containsExactly("Logo on the lanyard", "3 free tickets");
        assertThat(p.named(NamedSponsorship.AFTER_PARTY)).extracting(SponsorPackages.Benefit::what).containsExactly("First drink on them");
        assertThat(p.standard(SponsorTier.PLATINUM)).isEmpty();
        assertThat(p.cell(SponsorTier.GOLD, "Free tickets")).isEqualTo("3");
    }

    @Test
    void theSameBenefitInTheLevelAndTheNamedSponsorshipIsAddedOnce() {
        SponsorPackages p = SponsorPackages.of(List.of(line(SponsorTier.GOLD, null, "A stand", 14),
                line(null, NamedSponsorship.LUNCH_AND_LEARN, "a stand ", 14)));
        Sponsor s = sponsor(SponsorTier.GOLD, SponsorStatus.AGREED);
        s.setNamedSponsorship(NamedSponsorship.LUNCH_AND_LEARN);
        assertThat(p.missing(s, List.of())).extracting(SponsorBenefit::getWhat).containsExactly("A stand");
    }

    private static PackageBenefit line(SponsorTier tier, NamedSponsorship named, String what, int days) {
        PackageBenefit l = new PackageBenefit();
        l.setTier(tier);
        l.setNamedSponsorship(named);
        l.setWhat(what);
        l.setDaysBefore(days);
        return l;
    }
}
