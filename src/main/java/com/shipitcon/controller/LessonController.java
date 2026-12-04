package com.shipitcon.controller;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.LessonStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Lesson;
import com.shipitcon.repository.LessonRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Optional;

/** Lessons from past years, to act on this year. Shared by every edition. */
@Controller
@RequestMapping("/events/{eventId}/lessons")
public class LessonController extends CrudController<Lesson> {

    private final LessonRepository repository;

    public LessonController(Events events, LessonRepository repository) {
        super(events, "lessons");
        this.repository = repository;
    }

    @Override
    protected List<Lesson> list(Event event) {
        return repository.findAll(Sort.by("status", "area", "id"));
    }

    @Override
    protected void addListData(Event event, List<Lesson> items, Model model) {
        model.addAttribute("openCount", items.stream().filter(l -> l.getStatus() == LessonStatus.OPEN).count());
    }

    @Override
    protected Optional<Lesson> find(Event event, long id) {
        return repository.findById(id);
    }

    @Override
    protected Lesson create(Event event) {
        Lesson lesson = new Lesson();
        lesson.setLearnedIn(String.valueOf(event.getStartsOn().getYear()));
        return lesson;
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("areas", Area.values());
        model.addAttribute("statuses", LessonStatus.values());
    }

    @Override
    protected void save(Lesson item) {
        repository.save(item);
    }

    @Override
    protected void delete(Lesson item) {
        repository.delete(item);
    }
}
