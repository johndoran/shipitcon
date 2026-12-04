package com.shipitcon.controller;

import com.shipitcon.domain.DealStatus;
import com.shipitcon.domain.SupplierCategory;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Supplier;
import com.shipitcon.repository.SupplierRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Venues (main, speaker dinner, after party) and suppliers, grouped by what they're for. */
@Controller
@RequestMapping("/events/{eventId}/suppliers")
public class SupplierController extends ScopedCrudController<Supplier> {

    public SupplierController(Events events, SupplierRepository repository) {
        super(events, "suppliers", repository, Sort.by("category", "name"), Supplier::new);
    }

    @Override
    protected void addListData(Event event, List<Supplier> items, Model model) {
        Map<SupplierCategory, List<Supplier>> byCategory = items.stream()
                .collect(Collectors.groupingBy(Supplier::getCategory));
        model.addAttribute("groups", Arrays.stream(SupplierCategory.values())
                .filter(byCategory::containsKey)
                .collect(Collectors.toMap(Function.identity(), byCategory::get, (a, b) -> a, java.util.LinkedHashMap::new)));
        model.addAttribute("booked", items.stream().filter(s -> s.getStatus() == DealStatus.BOOKED).count());
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("categories", SupplierCategory.values());
        model.addAttribute("statuses", DealStatus.values());
    }
}
