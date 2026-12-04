package com.shipitcon.controller;

import com.shipitcon.domain.DealStatus;
import com.shipitcon.domain.SupplierCategory;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Supplier;
import com.shipitcon.repository.SupplierRepository;
import com.shipitcon.service.BudgetSummary;
import com.shipitcon.service.EventStatus;
import com.shipitcon.service.EventStatusService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * {@code /years/2027}: that year's events side by side (Belfast and Dublin, say), with the year's money added up.
 * Read only; everything is edited on the events themselves.
 */
@Controller
public class YearController {

    /** One event's column. {@code venue} is the booked main venue(s), else what's shortlisted. */
    public record Column(Event event, EventStatus status, String venue) {
    }

    private final Events events;
    private final EventStatusService status;
    private final SupplierRepository suppliers;

    public YearController(Events events, EventStatusService status, SupplierRepository suppliers) {
        this.events = events;
        this.status = status;
        this.suppliers = suppliers;
    }

    @GetMapping("/years/{year}")
    public String year(@PathVariable int year, Model model) {
        List<Column> columns = events.inYear(year).stream()
                .map(e -> new Column(e, status.status(e), venue(e)))
                .toList();
        List<BudgetSummary> budgets = columns.stream().map(c -> c.status().budget()).toList();
        model.addAttribute("year", year);
        model.addAttribute("columns", columns);
        model.addAttribute("expectedCost", sum(budgets.stream().map(BudgetSummary::expectedCost).toList()));
        model.addAttribute("income", sum(budgets.stream().map(BudgetSummary::income).toList()));
        model.addAttribute("net", sum(budgets.stream().map(BudgetSummary::net).toList()));
        model.addAttribute("module", "year");
        return "years/show";
    }

    private String venue(Event event) {
        List<Supplier> venues = suppliers.findByEventId(event.getId(), Sort.by("name")).stream()
                .filter(s -> s.getCategory() == SupplierCategory.VENUE && s.getStatus() != DealStatus.PASSED)
                .toList();
        List<Supplier> booked = venues.stream().filter(s -> s.getStatus() == DealStatus.BOOKED).toList();
        if (!booked.isEmpty()) {
            return booked.stream().map(Supplier::getName).collect(Collectors.joining(", "));
        }
        return venues.isEmpty() ? null : "Not booked (" + venues.size() + " shortlisted)";
    }

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().filter(v -> v != null).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
