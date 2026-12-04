package com.shipitcon.service;

import com.shipitcon.repository.PackageBenefitRepository;
import org.springframework.stereotype.Service;

/** The packages as they stand on the Sponsor packages page. */
@Service
public class PackageCatalogue {

    private final PackageBenefitRepository lines;

    public PackageCatalogue(PackageBenefitRepository lines) {
        this.lines = lines;
    }

    public SponsorPackages current() {
        return SponsorPackages.of(lines.findAllByOrderByIdAsc());
    }
}
