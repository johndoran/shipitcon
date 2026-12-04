package com.shipitcon.repository;

import com.shipitcon.entity.PackageBenefit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PackageBenefitRepository extends JpaRepository<PackageBenefit, Long> {

    /** In the order they were added, which is the order a package lists them. */
    List<PackageBenefit> findAllByOrderByIdAsc();
}
