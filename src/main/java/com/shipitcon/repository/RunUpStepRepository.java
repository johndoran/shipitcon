package com.shipitcon.repository;

import com.shipitcon.entity.RunUpStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RunUpStepRepository extends JpaRepository<RunUpStep, Long> {

    /** Earliest in the run-up first; same day in the order they were added. */
    List<RunUpStep> findAllByOrderByDaysBeforeDescIdAsc();
}
