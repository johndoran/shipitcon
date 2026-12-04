package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.SwagItem;
import com.shipitcon.repository.SwagItemRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Optional;

/** Swag in the cupboard. Shared by every edition: stock carries over, which is why it never says the year. */
@Controller
@RequestMapping("/events/{eventId}/swag")
public class SwagController extends CrudController<SwagItem> {

    private final SwagItemRepository repository;

    public SwagController(Events events, SwagItemRepository repository) {
        super(events, "swag");
        this.repository = repository;
    }

    @Override
    protected List<SwagItem> list(Event event) {
        return repository.findAll(Sort.by("name"));
    }

    @Override
    protected Optional<SwagItem> find(Event event, long id) {
        return repository.findById(id);
    }

    @Override
    protected SwagItem create(Event event) {
        return new SwagItem();
    }

    @Override
    protected void save(SwagItem item) {
        repository.save(item);
    }

    @Override
    protected void delete(SwagItem item) {
        repository.delete(item);
    }
}
