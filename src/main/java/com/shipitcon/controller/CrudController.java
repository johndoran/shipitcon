package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.EventScoped;
import com.shipitcon.entity.Owned;
import com.shipitcon.inbox.Notifications;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.security.Principal;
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

    /** Set by Spring after construction, so each module's constructor stays as it was. */
    @Autowired
    private Team team;
    @Autowired
    private OrganiserRepository organisers;
    @Autowired
    private Notifications notifications;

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
        binder.setDisallowedFields("id", "event", "event.*", "owner", "owner.*");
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

    /** The row, and how it looked before this request bound the form onto it (for who to tell after a save). */
    @ModelAttribute("item")
    public Object item(@ModelAttribute(name = "event", binding = false) Event event, @PathVariable(required = false) Long id,
                       HttpServletRequest request) {
        T item = id == null ? create(event) : find(event, id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        request.setAttribute(BEFORE, id == null ? Notifications.Before.NEW : Notifications.Before.of(item));
        return item;
    }

    private static final String BEFORE = CrudController.class.getName() + ".before";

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
        model.addAttribute("organisers", team.everyone());
        return module + "/form";
    }

    @PostMapping({"/new", "/{id}"})
    public String save(@ModelAttribute(name = "event", binding = false) Event event, @Valid @ModelAttribute("item") T item, BindingResult result,
                       @RequestParam Map<String, String> params, Model model, RedirectAttributes redirect,
                       HttpServletRequest request, Principal principal) {
        pickOwner(item, params.get("ownerId"), result);
        prepare(event, item, params, result);
        if (result.hasErrors()) {
            addFormData(event, model);
            model.addAttribute("organisers", team.everyone());
            return module + "/form";
        }
        save(item);
        if (item instanceof EventScoped scoped) {
            Notifications.Before before = (Notifications.Before) request.getAttribute(BEFORE);
            notifications.afterSave(event, item, before == null ? Notifications.Before.NEW : before, scoped.describe(),
                    "/events/" + event.getId() + "/" + module + "/" + scoped.getId(), principal == null ? null : principal.getName());
        }
        redirect.addFlashAttribute("flash", "Saved.");
        return redirectToList(event);
    }

    @PostMapping("/{id}/delete")
    public String delete(@ModelAttribute(name = "event", binding = false) Event event, @ModelAttribute(name = "item", binding = false) T item, RedirectAttributes redirect) {
        delete(item);
        redirect.addFlashAttribute("flash", "Deleted.");
        return redirectToList(event);
    }

    /** "Who's on it" comes as {@code ownerId}: blank for nobody, else someone on the Team. */
    private void pickOwner(T item, String ownerId, BindingResult result) {
        if (!(item instanceof Owned owned) || ownerId == null) {
            return;
        }
        if (ownerId.isBlank()) {
            owned.setOwner(null);
            return;
        }
        Optional<Organiser> owner;
        try {
            owner = organisers.findById(Long.parseLong(ownerId.trim()));
        } catch (NumberFormatException e) {
            owner = Optional.empty();
        }
        owner.ifPresentOrElse(owned::setOwner,
                () -> result.rejectValue("owner", "owner.unknown", "Pick someone on the Team."));
    }

    protected String redirectToList(Event event) {
        return "redirect:/events/" + event.getId() + "/" + module;
    }
}
