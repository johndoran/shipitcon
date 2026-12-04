package com.shipitcon.controller;

import com.shipitcon.domain.BudgetCategory;
import com.shipitcon.entity.BudgetLine;
import com.shipitcon.entity.Event;
import com.shipitcon.repository.BudgetLineRepository;
import com.shipitcon.service.EventStatusService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/** Costs (quoted, committed, paid) against income from sponsors and tickets. */
@Controller
@RequestMapping("/events/{eventId}/budget")
public class BudgetController extends ScopedCrudController<BudgetLine> {

    private final EventStatusService status;

    public BudgetController(Events events, BudgetLineRepository repository, EventStatusService status) {
        super(events, "budget", repository, Sort.by("category", "description"), BudgetLine::new);
        this.status = status;
    }

    @Override
    protected void addListData(Event event, List<BudgetLine> items, Model model) {
        model.addAttribute("summary", status.budget(event));
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("categories", BudgetCategory.values());
    }
}
