package com.shipitcon.controller;

import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Speaker;
import com.shipitcon.repository.SpeakerRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Speakers through the pipeline: idea, invited, submitted, shortlisted, confirmed (or declined). */
@Controller
@RequestMapping("/events/{eventId}/speakers")
public class SpeakerController extends ScopedCrudController<Speaker> {

    public SpeakerController(Events events, SpeakerRepository repository) {
        super(events, "speakers", repository, Sort.by("name"), Speaker::new);
    }

    @Override
    protected List<Speaker> list(Event event) {
        // Confirmed first, then down the pipeline, declined last; by name within each.
        List<SpeakerStatus> order = List.of(SpeakerStatus.CONFIRMED, SpeakerStatus.SHORTLISTED, SpeakerStatus.SUBMITTED,
                SpeakerStatus.INVITED, SpeakerStatus.PROSPECT, SpeakerStatus.DECLINED);
        return super.list(event).stream()
                .sorted(java.util.Comparator.comparing((Speaker s) -> order.indexOf(s.getStatus())))
                .toList();
    }

    @Override
    protected void addListData(Event event, List<Speaker> items, Model model) {
        Map<SpeakerStatus, Long> counts = new LinkedHashMap<>();
        Arrays.stream(SpeakerStatus.values()).forEach(s -> counts.put(s, items.stream().filter(i -> i.getStatus() == s).count()));
        model.addAttribute("counts", counts);
        model.addAttribute("travelOutstanding", items.stream().filter(Speaker::isTravelOutstanding).count());
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("statuses", SpeakerStatus.values());
    }
}
