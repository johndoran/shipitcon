package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import jakarta.validation.Valid;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * List, add, edit and delete for one module of one edition, under {@code /events/{eventId}/<module>}.
 * Templates are {@code <module>/list} and {@code <module>/form}; the row being edited is {@code item}.
 * An edit binds onto the stored row, found through the edition in the URL, so one edition's URL can't
 * reach another's row; {@code id} and {@code event} are never bound from the form.
 */
public abstract class CrudController<T> {

    protected final Events events;
    private final String module;

    protected CrudController(Events events, String module) {
        this.events = events;
        this.module = module;
    }

    protected abstract List<T> list(Event event);

    protected abstract Optional<T> find(Event event, long id);

    /** A new, unsaved row with its defaults, belonging to the edition. */
    protected abstract T create(Event event);

    protected abstract void save(T item);

    protected abstract void delete(T item);

    /** Anything the list page shows besides the rows: totals, warnings. */
    protected void addListData(Event event, List<T> items, Model model) {
    }

    /** Anything the form needs besides the row: choices for a select. */
    protected void addFormData(Event event, Model model) {
    }

    /** Fields the form sends that aren't plain properties (a speaker picked by id), and checks across fields. */
    protected void prepare(Event event, T item, Map<String, String> params, BindingResult result) {
    }

    @InitBinder("item")
    void bind(WebDataBinder binder) {
        binder.setDisallowedFields("id", "event", "event.*");
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @ModelAttribute("event")
    public Event event(@PathVariable long eventId) {
        return events.get(eventId);
    }

    @ModelAttribute("module")
    public String module() {
        return module;
    }

    @ModelAttribute("item")
    public Object item(@ModelAttribute(name = "event", binding = false) Event event, @PathVariable(required = false) Long id) {
        return id == null ? create(event) : find(event, id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping
    public String list(@ModelAttribute(name = "event", binding = false) Event event, Model model) {
        List<T> items = list(event);
        model.addAttribute("items", items);
        addListData(event, items, model);
        return module + "/list";
    }

    @GetMapping({"/new", "/{id}"})
    public String form(@ModelAttribute(name = "event", binding = false) Event event, Model model) {
        addFormData(event, model);
        return module + "/form";
    }

    @PostMapping({"/new", "/{id}"})
    public String save(@ModelAttribute(name = "event", binding = false) Event event, @Valid @ModelAttribute("item") T item, BindingResult result,
                       @RequestParam Map<String, String> params, Model model, RedirectAttributes redirect) {
        prepare(event, item, params, result);
        if (result.hasErrors()) {
            addFormData(event, model);
            return module + "/form";
        }
        save(item);
        redirect.addFlashAttribute("flash", "Saved.");
        return redirectToList(event);
    }

    @PostMapping("/{id}/delete")
    public String delete(@ModelAttribute(name = "event", binding = false) Event event, @ModelAttribute(name = "item", binding = false) T item, RedirectAttributes redirect) {
        delete(item);
        redirect.addFlashAttribute("flash", "Deleted.");
        return redirectToList(event);
    }

    protected String redirectToList(Event event) {
        return "redirect:/events/" + event.getId() + "/" + module;
    }
}
