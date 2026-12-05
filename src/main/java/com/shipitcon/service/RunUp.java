package com.shipitcon.service;

import com.shipitcon.domain.Area;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.RunUpStep;
import com.shipitcon.entity.Task;
import com.shipitcon.team.Organiser;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * A run-up plan: what has to happen, how many days before the first day, and who usually does it. The plan in use is
 * edited in the app ({@code run_up_step}, the Run-up plan page); {@link #STARTING} is what changesets 008, 010 and 011 put there.
 * "Add the standard run-up" turns the steps into tasks dated from the event's start, given to the step's person,
 * skipping any whose title the event already has, so pressing it twice (or after the plan changes) never duplicates.
 * Several come straight from the 2022 lessons (speaker point of contact, blank badge cards, sizes, no year on swag). Pure.
 */
public record RunUp(List<Milestone> milestones) {

    /** One step. {@code owner} may be null: nobody yet. */
    public record Milestone(String title, Area area, int daysBefore, Organiser owner) {
        public Milestone(String title, Area area, int daysBefore) {
            this(title, area, daysBefore, null);
        }
    }

    public static final List<Milestone> MILESTONES = List.of(
            new Milestone("Set the date and the budget", Area.GENERAL, 300),
            new Milestone("Shortlist and book the main venue", Area.VENUE, 270),
            new Milestone("Open the call for papers", Area.SPEAKERS, 240),
            new Milestone("Send sponsorship packages to prospects", Area.SPONSORS, 240),
            new Milestone("Invite keynote speakers", Area.SPEAKERS, 210),
            new Milestone("Put tickets on sale", Area.REGISTRATION, 180),
            new Milestone("Add each sponsor as they sign, with their level and any named sponsorship", Area.SPONSORS, 180),
            new Milestone("Book AV, catering and the photographer", Area.VENUE, 150),
            new Milestone("Pick this year's charity and ask them to take part", Area.CHARITY, 150),
            new Milestone("Close the call for papers", Area.SPEAKERS, 120),
            new Milestone("Pick the talks and reply to every submitter", Area.SPEAKERS, 100),
            new Milestone("Book speaker travel and hotels", Area.SPEAKERS, 90),
            new Milestone("Ask sponsors and local businesses for raffle prizes", Area.RAFFLE, 90),
            new Milestone("Publish the schedule", Area.SCHEDULE, 90),
            new Milestone("Add each sponsor's package and put someone on every benefit", Area.SPONSORS, 80),
            new Milestone("Book the speaker dinner", Area.VENUE, 75),
            new Milestone("Book the after-party venue", Area.VENUE, 75),
            new Milestone("Order swag: full range of T-shirt sizes, pens, big stickers, no year on it", Area.SWAG, 60),
            new Milestone("Get each sponsor's list of merch and leaflets", Area.SPONSORS, 45),
            new Milestone("Pick and order speaker gifts", Area.SPEAKERS, 45),
            new Milestone("Send speakers arrival details: where to check in, when to come, a contact number", Area.SPEAKERS, 30),
            new Milestone("Invite the speakers to the dinner", Area.SPEAKERS, 30),
            new Milestone("Chase promised raffle prizes and get them in hand", Area.RAFFLE, 21),
            new Milestone("Recruit volunteers, including one to look after speakers", Area.REGISTRATION, 21),
            new Milestone("Print speaker thank-you cards", Area.SPEAKERS, 21),
            new Milestone("Send badges to print, with plenty of blank cards", Area.REGISTRATION, 14),
            new Milestone("Get every speaker dinner answer and dietary need, and confirm numbers with the restaurant", Area.SPEAKERS, 10),
            new Milestone("Circulate who registered since badges went to print", Area.REGISTRATION, 7),
            new Milestone("Give the photographer a shot list, including the group speaker shot", Area.GENERAL, 7),
            new Milestone("Print raffle tickets and get a float and a bucket", Area.RAFFLE, 7),
            new Milestone("Pack spare Mac display adapters", Area.SCHEDULE, 3),
            new Milestone("Run sheet for the day", Area.GENERAL, 0),
            new Milestone("Thank the speakers and settle supplier invoices", Area.GENERAL, -3),
            new Milestone("Send the charity what we raised, and thank the raffle donors", Area.CHARITY, -14)
    );

    /** What changesets 008 and 010 seeded; {@code RunUpPlanTest} pins that the two agree. */
    public static final RunUp STARTING = new RunUp(MILESTONES);

    /** From the stored steps, in their order. */
    public static RunUp of(Collection<RunUpStep> steps) {
        return new RunUp(steps.stream()
                .map(s -> new Milestone(s.getTitle(), s.getArea(), s.getDaysBefore() == null ? 0 : s.getDaysBefore(), s.getOwner()))
                .toList());
    }

    /** New tasks for every step the event doesn't already have a task of that title for, due in order. */
    public List<Task> missingTasks(Event event, Collection<Task> existing) {
        Set<String> have = existing.stream().map(t -> key(t.getTitle())).collect(Collectors.toSet());
        Set<String> adding = new java.util.HashSet<>();
        return milestones.stream()
                .filter(m -> !have.contains(key(m.title())) && adding.add(key(m.title())))
                .map(m -> {
                    Task task = new Task();
                    task.setEvent(event);
                    task.setTitle(m.title());
                    task.setArea(m.area());
                    task.setDueOn(event.getStartsOn().minusDays(m.daysBefore()));
                    task.setOwner(m.owner());
                    return task;
                })
                .toList();
    }

    private static String key(String title) {
        return title == null ? "" : title.trim().toLowerCase(Locale.ROOT);
    }
}
