package com.shipitcon.service;

import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
import com.shipitcon.domain.PrizeStatus;
import com.shipitcon.entity.FollowsUp;
import com.shipitcon.entity.Partner;
import com.shipitcon.entity.RafflePrize;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Charity, partners and the raffle on one event. Pure.
 * <ul>
 * <li>Charities agreed: partners of kind charity who said yes.</li>
 * <li>Prizes counted: promised or in hand; their value adds up only those with a value.</li>
 * <li>To chase: partners and prizes not yet settled whose follow-up date is today or earlier, oldest first.</li>
 * </ul>
 */
public record Outreach(
        long charitiesAgreed,
        long partnersAgreed,
        long partnersAsking,
        BigDecimal raised,
        long prizesInHand,
        long prizesPromised,
        BigDecimal prizeValue,
        List<FollowsUp> toChase) {

    public static Outreach of(Collection<Partner> partners, Collection<RafflePrize> prizes, LocalDate today) {
        return new Outreach(
                partners.stream().filter(p -> p.getKind() == PartnerKind.CHARITY && p.getStatus() == OutreachStatus.AGREED).count(),
                partners.stream().filter(p -> p.getStatus() == OutreachStatus.AGREED).count(),
                partners.stream().filter(p -> !p.isSettled()).count(),
                partners.stream().map(Partner::getRaised).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
                prizes.stream().filter(p -> p.getStatus() == PrizeStatus.RECEIVED).count(),
                prizes.stream().filter(p -> p.getStatus() == PrizeStatus.PROMISED).count(),
                prizes.stream().filter(p -> p.getStatus().counted()).map(RafflePrize::getValue).filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add),
                Stream.<FollowsUp>concat(partners.stream(), prizes.stream())
                        .filter(f -> f.isDueForChase(today))
                        .sorted(Comparator.comparing(FollowsUp::getFollowUpOn))
                        .toList());
    }
}
