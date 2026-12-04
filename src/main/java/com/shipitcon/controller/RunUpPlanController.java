package com.shipitcon.controller;

import com.shipitcon.domain.Area;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.RunUpStep;
import com.shipitcon.repository.RunUpStepRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Optional;

/**
 * The standard run-up plan, step by step, shared by every event: agree it together, then "Add the standard run-up" on
 * an event's Run-up copies it in as tasks. Changing the plan doesn't change tasks already added.
 */
@Controller
@RequestMapping("/events/{eventId}/plan")
public class RunUpPlanController extends CrudController<RunUpStep> {

    private final RunUpStepRepository repository;

    public RunUpPlanController(Events events, RunUpStepRepository repository) {
        super(events, "plan");
        this.repository = repository;
    }

    @Override
    protected List<RunUpStep> list(Event event) {
        return repository.findAllByOrderByDaysBeforeDescIdAsc();
    }

    @Override
    protected void addListData(Event event, List<RunUpStep> items, Model model) {
        model.addAttribute("unowned", items.stream().filter(s -> s.getOwner() == null).count());
    }

    @Override
    protected Optional<RunUpStep> find(Event event, long id) {
        return repository.findById(id);
    }

    @Override
    protected RunUpStep create(Event event) {
        return new RunUpStep();
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("areas", Area.values());
    }

    @Override
    protected void save(RunUpStep item) {
        repository.save(item);
    }

    @Override
    protected void delete(RunUpStep item) {
        repository.delete(item);
    }
}
