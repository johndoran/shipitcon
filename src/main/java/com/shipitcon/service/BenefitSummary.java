package com.shipitcon.service;

import com.shipitcon.domain.BenefitStatus;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;

import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Sponsor benefits added up. Pure.
 * <ul>
 * <li><b>Owed</b>: the sponsor has said yes (agreed, invoiced, paid) and the benefit isn't delivered or not needed.
 * A prospect's or a declined sponsor's benefits are never owed.</li>
 * <li><b>Late</b>: owed and due before today.</li>
 * <li>Per sponsor: delivered of those that count (everything but not needed), and how many are owed and late.</li>
 * </ul>
 */
public record BenefitSummary(long owed, long late, Map<Long, PerSponsor> bySponsor) {

    public record PerSponsor(long delivered, long counted, long owed, long late) {

        public static final PerSponsor NONE = new PerSponsor(0, 0, 0, 0);
    }

    public static BenefitSummary of(Collection<SponsorBenefit> benefits, LocalDate today) {
        Map<Long, PerSponsor> bySponsor = new LinkedHashMap<>();
        benefits.stream().map(SponsorBenefit::getSponsor).filter(Objects::nonNull).map(Sponsor::getId).distinct()
                .forEach(id -> {
                    List<SponsorBenefit> mine = benefits.stream()
                            .filter(b -> b.getSponsor() != null && id.equals(b.getSponsor().getId())).toList();
                    bySponsor.put(id, new PerSponsor(
                            mine.stream().filter(b -> b.getStatus() == BenefitStatus.DELIVERED).count(),
                            mine.stream().filter(b -> b.getStatus() != BenefitStatus.NOT_NEEDED).count(),
                            mine.stream().filter(SponsorBenefit::isOwed).count(),
                            mine.stream().filter(b -> b.isLate(today)).count()));
                });
        return new BenefitSummary(
                benefits.stream().filter(SponsorBenefit::isOwed).count(),
                benefits.stream().filter(b -> b.isLate(today)).count(),
                bySponsor);
    }

    public PerSponsor of(Long sponsorId) {
        return bySponsor.getOrDefault(sponsorId, PerSponsor.NONE);
    }
}
