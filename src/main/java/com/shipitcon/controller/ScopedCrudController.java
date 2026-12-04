package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.EventScoped;
import com.shipitcon.repository.EventScopedRepository;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** A module whose rows belong to one edition. */
public abstract class ScopedCrudController<T extends EventScoped> extends CrudController<T> {

    protected final EventScopedRepository<T> repository;
    private final Sort sort;
    private final Supplier<T> factory;

    protected ScopedCrudController(Events events, String module, EventScopedRepository<T> repository,
                                   Sort sort, Supplier<T> factory) {
        super(events, module);
        this.repository = repository;
        this.sort = sort;
        this.factory = factory;
    }

    @Override
    protected List<T> list(Event event) {
        return repository.findByEventId(event.getId(), sort);
    }

    @Override
    protected Optional<T> find(Event event, long id) {
        return repository.findByIdAndEventId(id, event.getId());
    }

    @Override
    protected T create(Event event) {
        T item = factory.get();
        item.setEvent(event);
        return item;
    }

    @Override
    protected void save(T item) {
        repository.save(item);
    }

    @Override
    protected void delete(T item) {
        repository.delete(item);
    }
}
