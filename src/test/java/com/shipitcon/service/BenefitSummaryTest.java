package com.shipitcon.service;

import com.shipitcon.domain.BenefitStatus;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BenefitSummaryTest {

    static final LocalDate TODAY = LocalDate.of(2027, 5, 10);

    static Sponsor sponsor(long id, SponsorStatus status) {
        Sponsor s = SponsorPackagesTest.sponsor(SponsorTier.GOLD, status);
        s.setId(id);
        return s;
    }

    static SponsorBenefit benefit(Sponsor s, BenefitStatus status, LocalDate due) {
        SponsorBenefit b = new SponsorBenefit();
        b.setSponsor(s);
        b.setWhat("Stand");
        b.setStatus(status);
        b.setDueOn(due);
        return b;
    }

    @ParameterizedTest
    @EnumSource(SponsorStatus.class)
    void onlyASponsorWhoSaidYesIsOwedAnything(SponsorStatus status) {
        BenefitSummary s = BenefitSummary.of(List.of(benefit(sponsor(1, status), BenefitStatus.TO_DO, TODAY.minusDays(1))), TODAY);
        long expected = status.committed() ? 1 : 0;
        assertThat(s.owed()).isEqualTo(expected);
        assertThat(s.late()).isEqualTo(expected);
    }

    @Test
    void lateIsOwedAndDueBeforeToday() {
        Sponsor paid = sponsor(1, SponsorStatus.PAID);
        BenefitSummary s = BenefitSummary.of(List.of(
                benefit(paid, BenefitStatus.TO_DO, TODAY.minusDays(1)),
                benefit(paid, BenefitStatus.IN_PROGRESS, TODAY),
                benefit(paid, BenefitStatus.TO_DO, null),
                benefit(paid, BenefitStatus.DELIVERED, TODAY.minusDays(9)),
                benefit(paid, BenefitStatus.NOT_NEEDED, TODAY.minusDays(9))), TODAY);
        assertThat(s.owed()).isEqualTo(3);
        assertThat(s.late()).isEqualTo(1);
    }

    @Test
    void perSponsorDeliveredIsOutOfEverythingButNotNeeded() {
        Sponsor a = sponsor(1, SponsorStatus.AGREED);
        Sponsor b = sponsor(2, SponsorStatus.PROSPECT);
        BenefitSummary s = BenefitSummary.of(List.of(
                benefit(a, BenefitStatus.DELIVERED, null), benefit(a, BenefitStatus.TO_DO, TODAY.minusDays(2)),
                benefit(a, BenefitStatus.NOT_NEEDED, null), benefit(b, BenefitStatus.TO_DO, TODAY.minusDays(2))), TODAY);

        assertThat(s.of(1L)).isEqualTo(new BenefitSummary.PerSponsor(1, 2, 1, 1));
        assertThat(s.of(2L)).isEqualTo(new BenefitSummary.PerSponsor(0, 1, 0, 0));
        assertThat(s.of(99L)).isEqualTo(BenefitSummary.PerSponsor.NONE);
    }
}
