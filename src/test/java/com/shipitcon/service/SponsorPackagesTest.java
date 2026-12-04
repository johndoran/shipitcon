package com.shipitcon.service;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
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
        return SponsorPackages.allBenefits().stream().filter(b -> !SponsorPackages.cell(tier, b).isEmpty()).collect(Collectors.toSet());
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
        assertThat(SponsorPackages.cell(tier, "Free tickets")).isEqualTo(tickets == null ? "" : tickets);
    }

    @Test
    void thePackageIsDatedBackFromTheEventAndGivenToWhoeverIsOnTheSponsor() {
        Sponsor s = sponsor(SponsorTier.GOLD, SponsorStatus.AGREED);
        Organiser tom = new Organiser();
        s.setOwner(tom);
        List<SponsorBenefit> rows = SponsorPackages.missing(s, List.of());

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
        assertThat(SponsorPackages.missing(s, List.of(had))).extracting(SponsorBenefit::getWhat)
                .containsExactly("Logo on the rolling slides between talks", "A Community Spotlight slide");
    }

    @Test
    void theTableHasACellPerTier() {
        assertThat(SponsorPackages.table()).allSatisfy(r -> assertThat(r.cells()).hasSize(SponsorTier.values().length));
        assertThat(SponsorPackages.table().get(0).cells()).containsOnly("✓");
    }

    @ParameterizedTest
    @EnumSource(NamedSponsorship.class)
    void everyNamedSponsorshipAddsItsOwnSlideOnTopOfTheLevel(NamedSponsorship named) {
        Sponsor s = sponsor(SponsorTier.GOLD, SponsorStatus.AGREED);
        s.setNamedSponsorship(named);
        List<String> what = SponsorPackages.missing(s, List.of()).stream().map(SponsorBenefit::getWhat).toList();

        assertThat(what).startsWith(SponsorPackages.standard(SponsorTier.GOLD).stream().map(SponsorPackages.Benefit::what)
                .toArray(String[]::new));
        assertThat(what).anyMatch(w -> w.toLowerCase().contains("slide") && !w.equals("Logo on the rolling slides between talks"));
        assertThat(what).hasSize(SponsorPackages.standard(SponsorTier.GOLD).size() + SponsorPackages.named(named).size());
    }

    @Test
    void noNamedSponsorshipAddsNothing() {
        assertThat(SponsorPackages.named(null)).isEmpty();
        assertThat(SponsorPackages.namedTable()).hasSize(NamedSponsorship.values().length)
                .allSatisfy(r -> assertThat(r.adds()).isNotEmpty());
    }

    @Test
    void lunchAndLearnIsAStandOverLunchDueTwoWeeksOut() {
        Sponsor s = sponsor(SponsorTier.PLATINUM, SponsorStatus.PAID);
        s.setNamedSponsorship(NamedSponsorship.LUNCH_AND_LEARN);
        assertThat(SponsorPackages.missing(s, List.of()))
                .filteredOn(b -> b.getWhat().equals("Lunch and Learn at their stand over lunch"))
                .singleElement().extracting(SponsorBenefit::getDueOn).isEqualTo(DAY.minusDays(14));
    }
}
