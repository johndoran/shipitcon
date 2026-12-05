package com.shipitcon.controller;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.AttendeeRepository;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.LessonRepository;
import com.shipitcon.repository.ScheduleSlotRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.repository.SwagItemRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.RunUp;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole app on H2, signed in as an organiser: every page renders, saves, and stays inside its edition. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "john")
class AppTest {

    static final List<String> MODULES = List.of("tasks", "suppliers", "speakers", "schedule", "budget", "sponsors",
            "partners", "raffle", "attendees", "swag", "lessons", "dinner", "benefits", "packages", "plan");

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;
    @Autowired com.shipitcon.repository.SponsorRepository sponsorRows;
    @Autowired TaskRepository tasks;
    @Autowired SpeakerRepository speakers;
    @Autowired ScheduleSlotRepository slots;
    @Autowired AttendeeRepository attendees;
    @Autowired SwagItemRepository swag;
    @Autowired LessonRepository lessons;
    @Autowired Team team;
    @Autowired OrganiserRepository organisers;

    Event event;

    @BeforeEach
    void anEdition() {
        events.deleteAll();
        event = edition("ShipItCon 2027", LocalDate.of(2027, 9, 3));
    }

    private Organiser tom() {
        team.add("tom", "Tom", "a-long-enough-password");
        return organisers.findByUsername("tom").orElseThrow();
    }

    private Event edition(String name, LocalDate startsOn) {
        return edition(name, startsOn, "Dublin");
    }

    private Event edition(String name, LocalDate startsOn, String city) {
        Event e = new Event();
        e.setName(name);
        e.setStartsOn(startsOn);
        e.setCity(city);
        return events.save(e);
    }

    private String base() {
        return "/events/" + event.getId();
    }

    private static MockHttpServletRequestBuilder form(String url) {
        return post(url).with(csrf());
    }

    @Test
    @WithMockUser(username = "nobody", roles = {})
    void theHomePageOpensTheNextEdition() throws Exception {
        edition("ShipItCon 2020", LocalDate.of(2020, 9, 4));

        mvc.perform(get("/")).andExpect(redirectedUrl(base()));
    }

    @Test
    void withNoEditionsTheHomePageAsksForOne() throws Exception {
        events.deleteAll();

        mvc.perform(get("/")).andExpect(redirectedUrl("/events/new"));
    }

    @Test
    void theDashboardAndEditionPagesRender() throws Exception {
        mvc.perform(get(base())).andExpect(status().isOk()).andExpect(content().string(containsString("ShipItCon 2027")));
        mvc.perform(get(base() + "/edit")).andExpect(status().isOk());
        mvc.perform(get("/events")).andExpect(status().isOk());
        mvc.perform(get("/events/new")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"tasks", "suppliers", "speakers", "schedule", "budget", "sponsors", "partners", "raffle", "attendees", "swag", "lessons"})
    void everyModulesListAndNewFormRender(String module) throws Exception {
        mvc.perform(get(base() + "/" + module)).andExpect(status().isOk());
        mvc.perform(get(base() + "/" + module + "/new")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Delete"))));
    }

    @Test
    void anEditionCanBeAddedAndEdited() throws Exception {
        mvc.perform(form("/events/new").param("name", "ShipItCon 2028").param("startsOn", "2028-09-01")
                        .param("city", "Dublin").param("capacity", "400").param("ticketPrice", "79"))
                .andExpect(redirectedUrlPattern("/events/*"));
        Event added = events.findAll().stream().filter(e -> e.getName().equals("ShipItCon 2028")).findFirst().orElseThrow();
        assertThat(added.getCity()).isEqualTo("Dublin");
        // A new event comes with the standard run-up, choosing the date and booking the venue first
        List<Task> runUp = tasks.findByEventId(added.getId(), org.springframework.data.domain.Sort.by("dueOn"));
        assertThat(runUp).hasSize(RunUp.STARTING.milestones().size());
        assertThat(runUp).extracting(Task::getTitle).startsWith("Set the date and the budget", "Shortlist and book the main venue");
        assertThat(runUp.get(0).getDueOn()).isEqualTo(LocalDate.of(2028, 9, 1).minusDays(300));

        mvc.perform(form("/events/" + added.getId() + "/edit").param("name", "ShipItCon 2028").param("startsOn", "2028-09-02").param("city", "Dublin"))
                .andExpect(redirectedUrl("/events/" + added.getId()));
        assertThat(events.findById(added.getId()).orElseThrow().getStartsOn()).isEqualTo(LocalDate.of(2028, 9, 2));
    }

    @Test
    void anEditionThatEndsBeforeItStartsIsRefused() throws Exception {
        mvc.perform(form(base() + "/edit").param("name", "ShipItCon 2027").param("startsOn", "2027-09-03").param("endsOn", "2027-09-02").param("city", "Dublin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Can&#39;t end before it starts.")));
    }

    @Test
    void aTaskIsAddedEditedTickedAndDeleted() throws Exception {
        mvc.perform(form(base() + "/tasks/new").param("title", "Book the venue").param("area", "VENUE")
                        .param("status", "TODO").param("dueOn", "2027-01-10").param("ownerId", String.valueOf(tom().getId())))
                .andExpect(redirectedUrl(base() + "/tasks"));
        Task task = tasks.findByEventId(event.getId(), Sort.unsorted()).get(0);
        assertThat(task.getOwner().getUsername()).isEqualTo("tom");
        mvc.perform(get(base() + "/tasks")).andExpect(content().string(containsString("Tom")));

        mvc.perform(get(base() + "/tasks/" + task.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Book the venue"))).andExpect(content().string(containsString("Delete")));

        mvc.perform(form(base() + "/tasks/" + task.getId()).param("title", "Book the main venue").param("area", "VENUE").param("status", "DOING"))
                .andExpect(redirectedUrl(base() + "/tasks"));
        assertThat(tasks.findById(task.getId()).orElseThrow().getTitle()).isEqualTo("Book the main venue");

        mvc.perform(form(base() + "/tasks/" + task.getId() + "/toggle")).andExpect(redirectedUrl(base() + "/tasks"));
        assertThat(tasks.findById(task.getId()).orElseThrow().isDone()).isTrue();

        mvc.perform(form(base() + "/tasks/" + task.getId() + "/delete")).andExpect(redirectedUrl(base() + "/tasks"));
        assertThat(tasks.findById(task.getId())).isEmpty();
    }

    @Test
    void aFormWithErrorsIsShownAgainWithWhatWasTyped() throws Exception {
        mvc.perform(form(base() + "/speakers/new").param("name", "").param("status", "INVITED").param("email", "not-an-email")
                        .param("company", "Example Cloud"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Example Cloud")))
                .andExpect(content().string(containsString("has-error")));
        assertThat(speakers.findAll()).isEmpty();
    }

    @Test
    void anEditCanNotMoveARowToAnotherEditionOrChangeItsId() throws Exception {
        Event other = edition("ShipItCon 2028", LocalDate.of(2028, 9, 1));
        mvc.perform(form(base() + "/tasks/new").param("title", "Mine").param("area", "GENERAL").param("status", "TODO")
                .param("event", String.valueOf(other.getId())).param("event.id", String.valueOf(other.getId())).param("id", "999"));

        Task task = tasks.findAll().get(0);
        assertThat(tasks.findByIdAndEventId(task.getId(), event.getId())).isPresent();
        assertThat(task.getId()).isNotEqualTo(999L);
    }

    @Test
    void oneEditionsUrlCanNotReachAnothersRows() throws Exception {
        Event other = edition("ShipItCon 2028", LocalDate.of(2028, 9, 1));
        Task theirs = new Task();
        theirs.setEvent(other);
        theirs.setTitle("Theirs");
        tasks.save(theirs);

        mvc.perform(get(base() + "/tasks/" + theirs.getId())).andExpect(status().isNotFound());
        mvc.perform(form(base() + "/tasks/" + theirs.getId()).param("title", "Hijacked").param("area", "GENERAL").param("status", "TODO"))
                .andExpect(status().isNotFound());
        mvc.perform(form(base() + "/tasks/" + theirs.getId() + "/delete")).andExpect(status().isNotFound());
        assertThat(tasks.findById(theirs.getId()).orElseThrow().getTitle()).isEqualTo("Theirs");
    }

    @Test
    void aMissingEditionIs404() throws Exception {
        mvc.perform(get("/events/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/events/999999/tasks")).andExpect(status().isNotFound());
    }

    @Test
    void theStandardRunUpIsAddedOnce() throws Exception {
        mvc.perform(form(base() + "/tasks/run-up")).andExpect(redirectedUrl(base() + "/tasks"));
        mvc.perform(form(base() + "/tasks/run-up")).andExpect(redirectedUrl(base() + "/tasks"));

        List<Task> added = tasks.findByEventId(event.getId(), Sort.unsorted());
        assertThat(added).hasSize(RunUp.MILESTONES.size());
        mvc.perform(get(base() + "/tasks")).andExpect(status().isOk());
        mvc.perform(get(base())).andExpect(status().isOk());
    }

    @Test
    void aSlotTakesOnlyThisEditionsSpeakersAndMustEndAfterItStarts() throws Exception {
        Event other = edition("ShipItCon 2028", LocalDate.of(2028, 9, 1));
        Speaker theirs = new Speaker();
        theirs.setEvent(other);
        theirs.setName("Theirs");
        speakers.save(theirs);
        Speaker ours = new Speaker();
        ours.setEvent(event);
        ours.setName("Ada");
        speakers.save(ours);

        mvc.perform(slot("09:00", "09:45").param("speakerId", String.valueOf(theirs.getId())))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Pick one of this event")));
        mvc.perform(slot("09:00", "09:00")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Has to end after it starts.")));
        assertThat(slots.findAll()).isEmpty();

        mvc.perform(slot("09:00", "09:45").param("speakerId", String.valueOf(ours.getId())))
                .andExpect(redirectedUrl(base() + "/schedule"));
        assertThat(slots.findAll()).singleElement().satisfies(s -> assertThat(s.getSpeaker().getName()).isEqualTo("Ada"));

        // Ada isn't confirmed: the schedule says so.
        mvc.perform(get(base() + "/schedule")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ada isn&#39;t confirmed yet.")));
    }

    private MockHttpServletRequestBuilder slot(String from, String to) {
        return form(base() + "/schedule/new").param("title", "Opening keynote").param("kind", "KEYNOTE")
                .param("date", "2027-09-03").param("startsAt", from).param("endsAt", to);
    }

    @Test
    void everyOtherModuleSaves() throws Exception {
        mvc.perform(form(base() + "/suppliers/new").param("name", "Harbour Hall").param("category", "VENUE")
                .param("status", "QUOTED").param("quote", "18000").param("capacity", "450")).andExpect(redirectedUrl(base() + "/suppliers"));
        mvc.perform(form(base() + "/budget/new").param("description", "Venue hire").param("category", "VENUE")
                .param("quoted", "18000.50")).andExpect(redirectedUrl(base() + "/budget"));
        mvc.perform(form(base() + "/sponsors/new").param("name", "Example Cloud").param("tier", "PLATINUM")
                .param("status", "AGREED").param("amount", "15000")).andExpect(redirectedUrl(base() + "/sponsors"));
        mvc.perform(form(base() + "/attendees/new").param("name", "Aoife").param("ticketType", "PAID")
                .param("tshirtSize", "m")).andExpect(redirectedUrl(base() + "/attendees"));
        mvc.perform(form(base() + "/swag/new").param("name", "Pens").param("inStock", "5").param("reorderBelow", "100"))
                .andExpect(redirectedUrl(base() + "/swag"));
        mvc.perform(form(base() + "/lessons/new").param("text", "Order more pens").param("area", "SWAG").param("status", "OPEN"))
                .andExpect(redirectedUrl(base() + "/lessons"));

        for (String module : MODULES) {
            mvc.perform(get(base() + "/" + module)).andExpect(status().isOk());
        }
        mvc.perform(get(base() + "/budget")).andExpect(content().string(containsString("€18,000.50")));
        mvc.perform(get(base() + "/swag")).andExpect(content().string(containsString("Running low")));
        mvc.perform(get(base())).andExpect(status().isOk());
    }

    /** The forms post where their controller listens: a link expression with brackets once sent every Save to "${base} + '/' +?2". */
    @Test
    void everyModulesFormPostsBackToItsOwnUrl() throws Exception {
        for (String module : MODULES) {
            mvc.perform(get(base() + "/" + module + "/new"))
                    .andExpect(content().string(containsString("action=\"" + base() + "/" + module + "/new\"")));
        }
        mvc.perform(form(base() + "/sponsors/new").param("name", "Example Cloud").param("tier", "GOLD").param("status", "AGREED"));
        Long id = sponsorRows.findAll().stream().filter(x -> x.getName().equals("Example Cloud")).findFirst().orElseThrow().getId();
        mvc.perform(get(base() + "/sponsors/" + id))
                .andExpect(content().string(containsString("action=\"" + base() + "/sponsors/" + id + "\"")));
    }

    @Test
    void aBlankNameBecomesShipItConCityYearAndACityIsNeeded() throws Exception {
        mvc.perform(form("/events/new").param("name", "").param("city", "Belfast").param("startsOn", "2027-06-10"))
                .andExpect(redirectedUrlPattern("/events/*"));
        assertThat(events.findAll()).anySatisfy(e -> assertThat(e.getName()).isEqualTo("ShipItCon Belfast 2027"));

        mvc.perform(form("/events/new").param("name", "No city").param("startsOn", "2027-06-10"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("has-error")));
        assertThat(events.findAll()).noneMatch(e -> "No city".equals(e.getName()));
    }

    @Test
    void aYearShowsItsEventsSideBySide() throws Exception {
        edition("ShipItCon Belfast 2027", LocalDate.of(2027, 6, 10), "Belfast");
        edition("ShipItCon Dublin 2028", LocalDate.of(2028, 9, 1), "Dublin");

        mvc.perform(get("/years/2027")).andExpect(status().isOk())
                .andExpect(content().string(containsString("ShipItCon Belfast 2027")))
                .andExpect(content().string(containsString("ShipItCon 2027")))
                .andExpect(content().string(containsString("2 events this year")));
        mvc.perform(get("/years/2031")).andExpect(status().isNotFound());
        mvc.perform(get("/events")).andExpect(status().isOk()).andExpect(content().string(containsString("/years/2028")));
    }

    @Test
    void partnersAndRafflePrizesSaveAndShowOnTheTimeline() throws Exception {
        mvc.perform(form(base() + "/partners/new").param("name", "Example Charity").param("kind", "CHARITY")
                        .param("status", "ASKED").param("followUpOn", "2027-05-01").param("involvement", "Stand"))
                .andExpect(redirectedUrl(base() + "/partners"));
        mvc.perform(form(base() + "/raffle/new").param("prize", "Headphones").param("donor", "Example Cloud")
                        .param("status", "PROMISED").param("value", "300").param("followUpOn", "2027-08-20"))
                .andExpect(redirectedUrl(base() + "/raffle"));
        mvc.perform(form(base() + "/tasks/new").param("title", "Book the venue").param("area", "VENUE")
                .param("status", "TODO").param("dueOn", "2027-01-10"));

        mvc.perform(get(base() + "/partners")).andExpect(content().string(containsString("Example Charity")));
        mvc.perform(get(base() + "/raffle")).andExpect(content().string(containsString("€300")));
        mvc.perform(get(base() + "/timeline")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Book the venue")))
                .andExpect(content().string(containsString("Follow up: Example Charity (Asked)")))
                .andExpect(content().string(containsString("Raffle prize: Headphones from Example Cloud (Promised)")))
                .andExpect(content().string(containsString("January 2027")))
                .andExpect(content().string(containsString("September 2027")));
        mvc.perform(get(base() + "/timeline?show=all")).andExpect(status().isOk());
        mvc.perform(get(base())).andExpect(status().isOk()).andExpect(content().string(containsString("Charity &amp; raffle")));
    }

    @Test
    void checkInAndBadgesSentToPrint() throws Exception {
        mvc.perform(form(base() + "/attendees/new").param("name", "Aoife").param("ticketType", "PAID"));
        mvc.perform(form(base() + "/attendees/new").param("name", "Brian").param("ticketType", "SPEAKER"));

        mvc.perform(form(base() + "/attendees/badges-printed")).andExpect(redirectedUrl(base() + "/attendees"));
        assertThat(attendees.findAll()).allSatisfy(a -> assertThat(a.isBadgePrinted()).isTrue());

        mvc.perform(form(base() + "/attendees/new").param("name", "Ciara (late)").param("ticketType", "PAID"));
        mvc.perform(get(base() + "/attendees")).andExpect(content().string(containsString("1 people registered after the badges went to print")));

        Long aoife = attendees.findAll().stream().filter(a -> a.getName().equals("Aoife")).findFirst().orElseThrow().getId();
        mvc.perform(form(base() + "/attendees/" + aoife + "/check-in")).andExpect(redirectedUrl(base() + "/attendees"));
        assertThat(attendees.findById(aoife).orElseThrow().isCheckedIn()).isTrue();
    }

    @Test
    void lessonsFrom2022AndTheMerchStockTakeAreThereFromTheStart() throws Exception {
        assertThat(lessons.findAll()).anySatisfy(l -> assertThat(l.getText()).contains("Market Bar charged 12.5%"));
        assertThat(swag.findAll()).anySatisfy(s -> assertThat(s.getInStock()).isEqualTo(72));
        mvc.perform(get(base() + "/lessons")).andExpect(content().string(containsString("blank badge cards")));
    }

    @Test
    void deletingAnEditionTakesItsRowsButKeepsSwagAndLessons() throws Exception {
        mvc.perform(form(base() + "/tasks/run-up"));
        long lessonCount = lessons.count();
        long swagCount = swag.count();

        mvc.perform(form(base() + "/delete")).andExpect(redirectedUrl("/events"));

        assertThat(events.findById(event.getId())).isEmpty();
        assertThat(tasks.count()).isZero();
        assertThat(lessons.count()).isEqualTo(lessonCount);
        assertThat(swag.count()).isEqualTo(swagCount);
    }
}
