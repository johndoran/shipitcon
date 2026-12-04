package com.shipitcon.controller;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.TaskStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.RunUp;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** The run-up: every task by due date, with the standard run-up a button away. */
@Controller
@RequestMapping("/events/{eventId}/tasks")
public class TaskController extends ScopedCrudController<Task> {

    private final Clock clock;

    public TaskController(Events events, TaskRepository repository, Clock clock) {
        super(events, "tasks", repository, Sort.by("dueOn", "id"), Task::new);
        this.clock = clock;
    }

    @Override
    protected List<Task> list(Event event) {
        // Undated tasks after dated ones, done ones last.
        return super.list(event).stream()
                .sorted((a, b) -> {
                    int done = Boolean.compare(a.isDone(), b.isDone());
                    if (done != 0) {
                        return done;
                    }
                    if (a.getDueOn() == null || b.getDueOn() == null) {
                        return Boolean.compare(a.getDueOn() == null, b.getDueOn() == null);
                    }
                    return a.getDueOn().compareTo(b.getDueOn());
                })
                .toList();
    }

    @Override
    protected void addListData(Event event, List<Task> items, Model model) {
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("today", today);
        model.addAttribute("overdueCount", items.stream().filter(t -> t.isOverdue(today)).count());
        model.addAttribute("openCount", items.stream().filter(t -> !t.isDone()).count());
    }

    @Override
    protected void addFormData(Event event, Model model) {
        model.addAttribute("areas", Area.values());
        model.addAttribute("statuses", TaskStatus.values());
    }

    /** Adds the standard run-up's milestones the edition doesn't have yet, dated back from its start. */
    @PostMapping("/run-up")
    public String addRunUp(@ModelAttribute(name = "event", binding = false) Event event, RedirectAttributes redirect) {
        List<Task> missing = RunUp.missingTasks(event, repository.findByEventId(event.getId(), Sort.unsorted()));
        repository.saveAll(missing);
        redirect.addFlashAttribute("flash", missing.isEmpty()
                ? "You already have every task in the standard run-up."
                : "Added " + missing.size() + " tasks from the standard run-up.");
        return redirectToList(event);
    }

    /** Ticks a task done (or back to to-do) from the list. */
    @PostMapping("/{id}/toggle")
    public String toggle(@ModelAttribute(name = "event", binding = false) Event event, @ModelAttribute(name = "item", binding = false) Task task) {
        task.setStatus(task.isDone() ? TaskStatus.TODO : TaskStatus.DONE);
        repository.save(task);
        return redirectToList(event);
    }
}
