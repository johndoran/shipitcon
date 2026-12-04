package com.shipitcon.service;

import com.shipitcon.repository.RunUpStepRepository;
import org.springframework.stereotype.Service;

/** The run-up plan as it stands on the Run-up plan page. */
@Service
public class RunUpPlan {

    private final RunUpStepRepository steps;

    public RunUpPlan(RunUpStepRepository steps) {
        this.steps = steps;
    }

    public RunUp current() {
        return RunUp.of(steps.findAllByOrderByDaysBeforeDescIdAsc());
    }
}
