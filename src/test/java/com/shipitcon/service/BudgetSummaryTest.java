package com.shipitcon.service;

import com.shipitcon.domain.BudgetCategory;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.TicketType;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.BudgetLine;
import com.shipitcon.entity.Sponsor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BudgetSummaryTest {

    private static BigDecimal money(String value) {
        return value == null || value.isBlank() ? null : new BigDecimal(value);
    }

    private static BudgetLine line(BudgetCategory category, String quoted, String committed, String paid) {
        BudgetLine line = new BudgetLine();
        line.setCategory(category);
        line.setDescription("x");
        line.setQuoted(money(quoted));
        line.setCommitted(money(committed));
        line.setPaid(money(paid));
        return line;
    }

    private static Sponsor sponsor(SponsorStatus status, String amount, String paid) {
        Sponsor s = new Sponsor();
        s.setStatus(status);
        s.setAmount(money(amount));
        s.setAmountPaid(money(paid));
        return s;
    }

    private static Attendee attendee(TicketType type) {
        Attendee a = new Attendee();
        a.setTicketType(type);
        return a;
    }

    @ParameterizedTest(name = "quoted {0}, committed {1}, paid {2} → expected {3}, outstanding {4}")
    @CsvSource({
            "1000, ,     ,     1000, 0",     // only a quote: the quote
            "1000, 900,  ,     900,  900",   // committed beats quoted
            "1000, 900,  400,  900,  500",   // part paid: still the commitment, the rest outstanding
            "1000, 900,  950,  950,  0",     // paid more than committed: what was paid, nothing outstanding
            ",     ,     250,  250,  0",     // paid with no quote or commitment
            ",     ,     ,     0,    0"      // nothing at all
    })
    void aLineIsExpectedAtItsCommitmentElseItsQuoteButNeverBelowWhatWasPaid(
            String quoted, String committed, String paid, String expected, String outstanding) {
        BudgetLine line = line(BudgetCategory.VENUE, quoted, committed, paid);

        assertThat(BudgetSummary.expected(line)).isEqualByComparingTo(expected);
        assertThat(BudgetSummary.outstanding(line)).isEqualByComparingTo(outstanding);
    }

    @ParameterizedTest
    @EnumSource(value = SponsorStatus.class, names = {"AGREED", "INVOICED", "PAID"})
    void sponsorsWhoSaidYesCountAsIncome(SponsorStatus status) {
        BudgetSummary summary = BudgetSummary.of(List.of(), List.of(sponsor(status, "5000", "1000")), List.of(), null);

        assertThat(summary.sponsorIncome()).isEqualByComparingTo("5000");
        assertThat(summary.sponsorPaid()).isEqualByComparingTo("1000");
        assertThat(summary.sponsorPipeline()).isEqualByComparingTo("0");
    }

    @ParameterizedTest
    @EnumSource(value = SponsorStatus.class, names = {"PROSPECT", "CONTACTED"})
    void prospectsArePipelineNeverIncome(SponsorStatus status) {
        BudgetSummary summary = BudgetSummary.of(List.of(), List.of(sponsor(status, "5000", null)), List.of(), null);

        assertThat(summary.sponsorIncome()).isEqualByComparingTo("0");
        assertThat(summary.sponsorPipeline()).isEqualByComparingTo("5000");
    }

    @Test
    void declinedSponsorsCountNowhere() {
        BudgetSummary summary = BudgetSummary.of(List.of(), List.of(sponsor(SponsorStatus.DECLINED, "5000", null)), List.of(), null);

        assertThat(summary.sponsorIncome()).isEqualByComparingTo("0");
        assertThat(summary.sponsorPipeline()).isEqualByComparingTo("0");
    }

    @Test
    void onlyPaidTicketsBringIncome() {
        List<Attendee> people = List.of(attendee(TicketType.PAID), attendee(TicketType.PAID),
                attendee(TicketType.SPEAKER), attendee(TicketType.VOLUNTEER), attendee(TicketType.COMPLIMENTARY));

        BudgetSummary summary = BudgetSummary.of(List.of(), List.of(), people, new BigDecimal("79.50"));

        assertThat(summary.paidTickets()).isEqualTo(2);
        assertThat(summary.ticketIncome()).isEqualByComparingTo("159.00");
    }

    @Test
    void noTicketPriceMeansNoTicketIncome() {
        BudgetSummary summary = BudgetSummary.of(List.of(), List.of(), List.of(attendee(TicketType.PAID)), null);

        assertThat(summary.ticketIncome()).isEqualByComparingTo("0");
    }

    @Test
    void netIsIncomeLessExpectedCostAndCategoriesAddUp() {
        List<BudgetLine> lines = List.of(
                line(BudgetCategory.VENUE, "18000", null, null),
                line(BudgetCategory.AV, "4200", "4200", "2100"),
                line(BudgetCategory.AV, "500", null, null));
        List<Sponsor> sponsors = List.of(sponsor(SponsorStatus.PAID, "15000", "15000"), sponsor(SponsorStatus.PROSPECT, "4000", null));

        BudgetSummary summary = BudgetSummary.of(lines, sponsors, List.of(attendee(TicketType.PAID)), new BigDecimal("100"));

        assertThat(summary.expectedCost()).isEqualByComparingTo("22700");
        assertThat(summary.income()).isEqualByComparingTo("15100");
        assertThat(summary.net()).isEqualByComparingTo("-7600");
        assertThat(summary.outstanding()).isEqualByComparingTo("2100");
        assertThat(summary.categories()).extracting(BudgetSummary.CategoryTotal::category)
                .containsExactly(BudgetCategory.VENUE, BudgetCategory.AV);
        assertThat(summary.categories().get(1).expected()).isEqualByComparingTo("4700");
        assertThat(summary.quoted()).isEqualByComparingTo("22700");
    }

    @Test
    void anEmptyBudgetIsZeroNotNull() {
        BudgetSummary summary = BudgetSummary.of(List.of(), List.of(), List.of(), null);

        assertThat(summary.net()).isEqualByComparingTo("0");
        assertThat(summary.categories()).isEmpty();
    }
}
