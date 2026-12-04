package com.shipitcon.service;

import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
import com.shipitcon.domain.PrizeStatus;
import com.shipitcon.entity.Partner;
import com.shipitcon.entity.RafflePrize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OutreachTest {

    static final LocalDate TODAY = LocalDate.of(2027, 5, 10);

    static Partner partner(PartnerKind kind, OutreachStatus status, LocalDate followUp, String raised) {
        Partner p = new Partner();
        p.setName(kind + " " + status);
        p.setKind(kind);
        p.setStatus(status);
        p.setFollowUpOn(followUp);
        p.setRaised(raised == null ? null : new BigDecimal(raised));
        return p;
    }

    static RafflePrize prize(PrizeStatus status, String value, LocalDate followUp) {
        RafflePrize r = new RafflePrize();
        r.setPrize("Prize " + status);
        r.setStatus(status);
        r.setValue(value == null ? null : new BigDecimal(value));
        r.setFollowUpOn(followUp);
        return r;
    }

    @Test
    void countsCharitiesAndPartnersAndAddsUpWhatWasRaised() {
        Outreach o = Outreach.of(List.of(
                partner(PartnerKind.CHARITY, OutreachStatus.AGREED, null, "1200.50"),
                partner(PartnerKind.MEDIA, OutreachStatus.AGREED, null, null),
                partner(PartnerKind.CHARITY, OutreachStatus.ASKED, null, null),
                partner(PartnerKind.COMMUNITY, OutreachStatus.DECLINED, null, "10")), List.of(), TODAY);

        assertThat(o.charitiesAgreed()).isEqualTo(1);
        assertThat(o.partnersAgreed()).isEqualTo(2);
        assertThat(o.partnersAsking()).isEqualTo(1);
        assertThat(o.raised()).isEqualByComparingTo("1210.50");
    }

    @Test
    void prizeValueCountsOnlyPromisedAndInHand() {
        Outreach o = Outreach.of(List.of(), List.of(
                prize(PrizeStatus.RECEIVED, "300", null),
                prize(PrizeStatus.PROMISED, "79", null),
                prize(PrizeStatus.PROMISED, null, null),
                prize(PrizeStatus.ASKED, "1000", null),
                prize(PrizeStatus.DECLINED, "500", null)), TODAY);

        assertThat(o.prizesInHand()).isEqualTo(1);
        assertThat(o.prizesPromised()).isEqualTo(2);
        assertThat(o.prizeValue()).isEqualByComparingTo("379");
    }

    @Test
    void toChaseIsUnsettledWithAFollowUpTodayOrEarlierOldestFirst() {
        Partner lateAsk = partner(PartnerKind.CHARITY, OutreachStatus.ASKED, TODAY.minusDays(3), null);
        RafflePrize dueToday = prize(PrizeStatus.PROMISED, null, TODAY);
        Outreach o = Outreach.of(List.of(
                        lateAsk,
                        partner(PartnerKind.CHARITY, OutreachStatus.TALKING, TODAY.plusDays(1), null),
                        partner(PartnerKind.CHARITY, OutreachStatus.AGREED, TODAY.minusDays(10), null),
                        partner(PartnerKind.CHARITY, OutreachStatus.TO_ASK, null, null)),
                List.of(dueToday, prize(PrizeStatus.RECEIVED, null, TODAY.minusDays(5))), TODAY);

        assertThat(o.toChase()).containsExactly(lateAsk, dueToday);
    }

    @ParameterizedTest
    @EnumSource(OutreachStatus.class)
    void onlyAgreedAndDeclinedPartnersAreSettled(OutreachStatus status) {
        assertThat(status.settled()).isEqualTo(status == OutreachStatus.AGREED || status == OutreachStatus.DECLINED);
    }

    @ParameterizedTest
    @EnumSource(PrizeStatus.class)
    void onlyInHandAndDeclinedPrizesAreSettledAndOnlyPromisedOrInHandCount(PrizeStatus status) {
        assertThat(status.settled()).isEqualTo(status == PrizeStatus.RECEIVED || status == PrizeStatus.DECLINED);
        assertThat(status.counted()).isEqualTo(status == PrizeStatus.RECEIVED || status == PrizeStatus.PROMISED);
    }
}
