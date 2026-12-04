package com.shipitcon.service;

import com.shipitcon.domain.BudgetCategory;
import com.shipitcon.domain.TicketType;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.BudgetLine;
import com.shipitcon.entity.Sponsor;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Where the money stands. A cost is <b>expected</b> at what we've committed to, else what it was quoted at,
 * and never less than what's already been paid. Income is sponsors who said yes (agreed, invoiced, paid)
 * plus paid tickets at the ticket price; prospects are <b>pipeline</b>, shown apart and never counted.
 */
public record BudgetSummary(
        List<CategoryTotal> categories,
        BigDecimal quoted,
        BigDecimal committed,
        BigDecimal paid,
        BigDecimal expectedCost,
        BigDecimal outstanding,
        BigDecimal sponsorIncome,
        BigDecimal sponsorPaid,
        BigDecimal sponsorPipeline,
        long paidTickets,
        BigDecimal ticketIncome,
        BigDecimal income,
        BigDecimal net) {

    /** One category's lines added up. Categories with no lines are left out. */
    public record CategoryTotal(BudgetCategory category, BigDecimal quoted, BigDecimal committed,
                                BigDecimal paid, BigDecimal expected) {
    }

    public static BudgetSummary of(Collection<BudgetLine> lines, Collection<Sponsor> sponsors,
                                   Collection<Attendee> attendees, BigDecimal ticketPrice) {
        List<CategoryTotal> categories = Arrays.stream(BudgetCategory.values())
                .map(c -> total(c, lines.stream().filter(l -> l.getCategory() == c).toList()))
                .filter(Objects::nonNull)
                .toList();
        BigDecimal quoted = sum(categories.stream().map(CategoryTotal::quoted));
        BigDecimal committed = sum(categories.stream().map(CategoryTotal::committed));
        BigDecimal paid = sum(categories.stream().map(CategoryTotal::paid));
        BigDecimal expected = sum(categories.stream().map(CategoryTotal::expected));
        BigDecimal outstanding = sum(lines.stream().map(BudgetSummary::outstanding));

        BigDecimal sponsorIncome = sum(sponsors.stream().filter(s -> s.getStatus().committed()).map(Sponsor::getAmount));
        BigDecimal sponsorPaid = sum(sponsors.stream().filter(s -> s.getStatus().committed()).map(Sponsor::getAmountPaid));
        BigDecimal pipeline = sum(sponsors.stream().filter(s -> s.getStatus().inPipeline()).map(Sponsor::getAmount));
        long paidTickets = attendees.stream().filter(a -> a.getTicketType() == TicketType.PAID).count();
        BigDecimal ticketIncome = orZero(ticketPrice).multiply(BigDecimal.valueOf(paidTickets));
        BigDecimal income = sponsorIncome.add(ticketIncome);

        return new BudgetSummary(categories, quoted, committed, paid, expected, outstanding,
                sponsorIncome, sponsorPaid, pipeline, paidTickets, ticketIncome, income, income.subtract(expected));
    }

    /** What a line is expected to cost: committed, else quoted, but never less than paid. */
    static BigDecimal expected(BudgetLine line) {
        BigDecimal base = line.getCommitted() != null ? line.getCommitted() : orZero(line.getQuoted());
        return base.max(orZero(line.getPaid()));
    }

    /** Committed but not yet paid. */
    static BigDecimal outstanding(BudgetLine line) {
        return orZero(line.getCommitted()).subtract(orZero(line.getPaid())).max(BigDecimal.ZERO);
    }

    private static CategoryTotal total(BudgetCategory category, List<BudgetLine> lines) {
        if (lines.isEmpty()) {
            return null;
        }
        return new CategoryTotal(category,
                sum(lines.stream().map(BudgetLine::getQuoted)),
                sum(lines.stream().map(BudgetLine::getCommitted)),
                sum(lines.stream().map(BudgetLine::getPaid)),
                sum(lines.stream().map(BudgetSummary::expected)));
    }

    private static BigDecimal sum(java.util.stream.Stream<BigDecimal> values) {
        return values.map(BudgetSummary::orZero).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
