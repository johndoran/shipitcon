package com.shipitcon.controller;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.PackageBenefit;
import com.shipitcon.repository.PackageBenefitRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The standard packages, one line per benefit, shared by every event. Editing one doesn't change benefits already
 * added to a sponsor: those are their own rows.
 */
@Controller
@RequestMapping("/events/{eventId}/packages")
public class PackageController extends CrudController<PackageBenefit> {

    private final PackageBenefitRepository repository;

    public PackageController(Events events, PackageBenefitRepository repository) {
        super(events, "packages");
        this.repository = repository;
    }

    /** One level or named sponsorship and its lines, for the list page. */
    public record Group(String label, String key, List<PackageBenefit> lines) {
    }

    @Override
    protected List<PackageBenefit> list(Event event) {
        return repository.findAllByOrderByIdAsc();
    }

    @Override
    protected void addListData(Event event, List<PackageBenefit> items, Model model) {
        model.addAttribute("levels", Arrays.stream(SponsorTier.values())
                .map(t -> new Group(t.label(), "tier=" + t.name(), items.stream().filter(l -> l.getTier() == t).toList()))
                .toList());
        model.addAttribute("namedGroups", Arrays.stream(NamedSponsorship.values())
                .map(n -> new Group(n.label(), "namedSponsorship=" + n.name(),
                        items.stream().filter(l -> l.getTier() == null && l.getNamedSponsorship() == n).toList()))
                .toList());
    }

    @Override
    protected Optional<PackageBenefit> find(Event event, long id) {
        return repository.findById(id);
    }

    @Override
    protected PackageBenefit create(Event event) {
        PackageBenefit line = new PackageBenefit();
        // "+ Add to this" on a package links here with ?tier= or ?namedSponsorship= to preselect it
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            line.setTier(parse(SponsorTier.class, attrs.getRequest().getParameter("tier")));
            if (line.getTier() == null) {
                line.setNamedSponsorship(parse(NamedSponsorship.class, attrs.getRequest().getParameter("namedSponsorship")));
            }
        }
        return line;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        try {
            return value == null || value.isBlank() ? null : Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("tiers", SponsorTier.values());
        model.addAttribute("namedSponsorships", NamedSponsorship.values());
    }

    /** A line belongs to exactly one level or one named sponsorship. */
    @Override
    protected void prepare(Event event, PackageBenefit item, Map<String, String> params, BindingResult result) {
        if ((item.getTier() == null) == (item.getNamedSponsorship() == null)) {
            result.rejectValue("tier", "package.owner", "Pick a level or a named sponsorship, not both.");
        }
    }

    @Override
    protected void save(PackageBenefit item) {
        repository.save(item);
    }

    @Override
    protected void delete(PackageBenefit item) {
        repository.delete(item);
    }
}
