package com.shipitcon.service;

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
        assertThat(kinds(tier)).contains("Logo on the website", "Logo on the holding and thank-you slides");
    }

    @ParameterizedTest
    @CsvSource({"HEADLINE,GOLD", "GOLD,SILVER", "SILVER,BRONZE", "BRONZE,IN_KIND"})
    void aRicherTierGetsEverythingThePoorerOneDoes(SponsorTier richer, SponsorTier poorer) {
        assertThat(kinds(richer)).containsAll(kinds(poorer));
    }

    @ParameterizedTest
    @CsvSource({"HEADLINE,6", "GOLD,4", "SILVER,2", "BRONZE,1", "IN_KIND,''"})
    void ticketsGoDownTheTiers(SponsorTier tier, String tickets) {
        assertThat(SponsorPackages.cell(tier, "Free tickets")).isEqualTo(tickets == null ? "" : tickets);
    }

    @Test
    void thePackageIsDatedBackFromTheEventAndGivenToWhoeverIsOnTheSponsor() {
        Sponsor s = sponsor(SponsorTier.SILVER, SponsorStatus.AGREED);
        Organiser tom = new Organiser();
        s.setOwner(tom);
        List<SponsorBenefit> rows = SponsorPackages.missing(s, List.of());

        assertThat(rows).extracting(SponsorBenefit::getWhat)
                .containsExactly("Logo on the website", "Thank-you post on social media", "2 free tickets",
                        "Logo on the holding and thank-you slides");
        assertThat(rows.get(0).getDueOn()).isEqualTo(DAY.minusDays(60));
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.getSponsor()).isSameAs(s);
            assertThat(r.getOwner()).isSameAs(tom);
        });
    }

    @Test
    void addingItAgainOnlyAddsWhatsMissingMatchedInAnyCase() {
        Sponsor s = sponsor(SponsorTier.BRONZE, SponsorStatus.AGREED);
        SponsorBenefit had = new SponsorBenefit();
        had.setWhat("  LOGO ON THE WEBSITE ");
        assertThat(SponsorPackages.missing(s, List.of(had))).extracting(SponsorBenefit::getWhat)
                .containsExactly("1 free ticket", "Logo on the holding and thank-you slides");
    }

    @Test
    void theTableHasACellPerTier() {
        assertThat(SponsorPackages.table()).allSatisfy(r -> assertThat(r.cells()).hasSize(SponsorTier.values().length));
        assertThat(SponsorPackages.table().get(0).cells()).containsOnly("✓");
    }
}
