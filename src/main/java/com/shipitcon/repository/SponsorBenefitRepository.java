package com.shipitcon.repository;

import com.shipitcon.entity.SponsorBenefit;

import java.util.List;

public interface SponsorBenefitRepository extends EventScopedRepository<SponsorBenefit> {

    List<SponsorBenefit> findBySponsorIdOrderByDueOnAscIdAsc(Long sponsorId);
}
