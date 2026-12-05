package com.shipitcon.controller;

import com.shipitcon.domain.Area;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.RafflePrice;
import com.shipitcon.entity.RunUpStep;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.RafflePriceRepository;
import com.shipitcon.repository.RunUpStepRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.RunUp;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The editable run-up plan, who does what, and the raffle's prices, through the whole app. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "john")
class RunUpPlanAndRaffleTest {

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;
    @Autowired TaskRepository tasks;
    @Autowired RunUpStepRepository steps;
    @Autowired RafflePriceRepository prices;
    @Autowired Team team;
    @Autowired OrganiserRepository organisers;

    Event event;
    Organiser tom;

    @BeforeEach
    void setUp() {
        events.deleteAll();
        Event e = new Event();
        e.setName("ShipItCon Dublin 2027");
        e.setCity("Dublin");
        e.setStartsOn(LocalDate.of(2027, 9, 3));
        event = events.save(e);
        tom = organisers.findByUsername("tom").orElseGet(() -> {
            team.add("tom", "Tom", "a-long-enough-password");
            return organisers.findByUsername("tom").orElseThrow();
        });
    }

    /** Other suites expect the starting plan; put it back the way changeset 008 left it. */
    @AfterEach
    void restoreTheStartingPlan() {
        steps.deleteAll();
        steps.saveAll(RunUp.STARTING.milestones().stream().map(m -> {
            RunUpStep s = new RunUpStep();
            s.setTitle(m.title());
            s.setArea(m.area());
            s.setDaysBefore(m.daysBefore());
            return s;
        }).toList());
    }

    private String base() {
        return "/events/" + event.getId();
    }

    private static MockHttpServletRequestBuilder form(String url) {
        return post(url).with(csrf());
    }

    private RunUpStep step(String title) {
        return steps.findAllByOrderByDaysBeforeDescIdAsc().stream().filter(s -> s.getTitle().equals(title)).findFirst().orElseThrow();
    }

    @Test
    void theChangesetSeedsTheStartingPlanInOrder() {
        assertThat(steps.findAllByOrderByDaysBeforeDescIdAsc()).extracting(RunUpStep::getTitle, RunUpStep::getArea, RunUpStep::getDaysBefore)
                .containsExactlyElementsOf(RunUp.STARTING.milestones().stream()
                        .map(m -> org.assertj.core.groups.Tuple.tuple(m.title(), m.area(), m.daysBefore())).toList());
    }

    @Test
    void anAgreedPlanBecomesTheEventsTasksGivenToWhoeverIsOnEachStep() throws Exception {
        RunUpStep keynotes = step("Invite keynote speakers");
        mvc.perform(form(base() + "/plan/" + keynotes.getId()).param("title", "Invite keynote speakers")
                        .param("area", "SPEAKERS").param("daysBefore", "220").param("ownerId", String.valueOf(tom.getId())))
                .andExpect(redirectedUrl(base() + "/plan"));
        mvc.perform(form(base() + "/plan/new").param("title", "Agree the plan over coffee").param("area", "GENERAL")
                .param("daysBefore", "320").param("ownerId", "")).andExpect(redirectedUrl(base() + "/plan"));
        mvc.perform(form(base() + "/plan/" + step("Print speaker thank-you cards").getId() + "/delete"))
                .andExpect(redirectedUrl(base() + "/plan"));
        mvc.perform(get(base() + "/plan")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Agree the plan over coffee")))
                .andExpect(content().string(not(containsString("Print speaker thank-you cards"))));

        mvc.perform(form(base() + "/tasks/run-up")).andExpect(redirectedUrl(base() + "/tasks"));

        List<Task> added = tasks.findByEventId(event.getId(), Sort.unsorted());
        assertThat(added).hasSize(RunUp.STARTING.milestones().size());
        assertThat(added).filteredOn(t -> t.getTitle().equals("Invite keynote speakers")).singleElement().satisfies(t -> {
            assertThat(t.getOwner().getUsername()).isEqualTo("tom");
            assertThat(t.getDueOn()).isEqualTo(LocalDate.of(2027, 9, 3).minusDays(220));
        });
        assertThat(added).extracting(Task::getTitle).contains("Agree the plan over coffee").doesNotContain("Print speaker thank-you cards");
    }

    @Test
    void theStartingPlanHasSponsorAndSpeakerGiftSteps() {
        assertThat(RunUp.STARTING.milestones()).extracting(RunUp.Milestone::title).contains(
                "Add each sponsor as they sign, with their level and any named sponsorship",
                "Add each sponsor's package and put someone on every benefit",
                "Pick and order speaker gifts",
                "Book the speaker dinner", "Book the after-party venue", "Invite the speakers to the dinner")
                .doesNotContain("Book the speaker dinner and after-party venues");
    }

    @Test
    void aStepCanBeRemovedFromThePlanPageWithoutTouchingEventsThatHaveIt() throws Exception {
        RunUpStep gifts = step("Pick and order speaker gifts");
        mvc.perform(form(base() + "/tasks/run-up")).andExpect(status().is3xxRedirection());
        mvc.perform(get(base() + "/plan")).andExpect(content().string(containsString(base() + "/plan/" + gifts.getId() + "/delete")));

        mvc.perform(form(base() + "/plan/" + gifts.getId() + "/delete")).andExpect(redirectedUrl(base() + "/plan"));

        assertThat(steps.findById(gifts.getId())).isEmpty();
        mvc.perform(get(base() + "/plan")).andExpect(content().string(not(containsString("Pick and order speaker gifts"))));
        assertThat(tasks.findAll()).filteredOn(t -> t.getEvent().getId().equals(event.getId()))
                .extracting(Task::getTitle).contains("Pick and order speaker gifts");
    }

    @Test
    void aStepNeedsATitleAndASensibleDay() throws Exception {
        long before = steps.count();
        mvc.perform(form(base() + "/plan/new").param("title", "").param("area", "GENERAL").param("daysBefore", "7"))
                .andExpect(status().isOk());
        mvc.perform(form(base() + "/plan/new").param("title", "Years ahead").param("area", "GENERAL").param("daysBefore", "5000"))
                .andExpect(status().isOk());
        assertThat(steps.count()).isEqualTo(before);
    }

    @Test
    void theRunUpAndTimelineCanShowJustOnePersonsThings() throws Exception {
        Task mine = new Task();
        mine.setEvent(event);
        mine.setTitle("Tom's job");
        mine.setDueOn(LocalDate.of(2027, 5, 1));
        mine.setOwner(tom);
        Task other = new Task();
        other.setEvent(event);
        other.setTitle("Nobody's job");
        other.setDueOn(LocalDate.of(2027, 5, 2));
        tasks.saveAll(List.of(mine, other));

        mvc.perform(get(base() + "/tasks").param("who", "TOM"))
                .andExpect(content().string(containsString("Tom&#39;s job")))
                .andExpect(content().string(not(containsString("Nobody&#39;s job"))));
        mvc.perform(get(base() + "/timeline").param("who", "tom"))
                .andExpect(content().string(containsString("Tom&#39;s job")))
                .andExpect(content().string(not(containsString("Nobody&#39;s job"))))
                .andExpect(content().string(containsString("ShipItCon Dublin 2027")));
        mvc.perform(get(base() + "/timeline"))
                .andExpect(content().string(containsString("Nobody&#39;s job")));
    }

    @Test
    void theRaffleTakesThe2026PricesOnceAndQuotesTheDesk() throws Exception {
        mvc.perform(get(base() + "/raffle")).andExpect(content().string(containsString("Use the 2026 prices")));
        mvc.perform(form(base() + "/raffle/use-2026-prices")).andExpect(redirectedUrl(base() + "/raffle"));
        mvc.perform(form(base() + "/raffle/use-2026-prices"));
        assertThat(prices.findByEventId(event.getId(), Sort.unsorted())).extracting(RafflePrice::getLines).containsExactlyInAnyOrder(1, 3);

        mvc.perform(get(base() + "/raffle")).andExpect(status().isOk())
                .andExpect(content().string(containsString("3 for €20 + 2 × €10")))
                .andExpect(content().string(not(containsString("Use the 2026 prices"))));

        mvc.perform(form(base() + "/raffle/prices/new").param("lines", "10").param("price", "50"))
                .andExpect(redirectedUrl(base() + "/raffle"));
        mvc.perform(get(base() + "/raffle")).andExpect(content().string(containsString("10 lines for €50")));
        mvc.perform(form(base() + "/raffle/prices/new").param("lines", "0").param("price", "5")).andExpect(status().isOk());
        assertThat(prices.findByEventId(event.getId(), Sort.unsorted())).hasSize(3);
        mvc.perform(get(base() + "/raffle/prices")).andExpect(redirectedUrl(base() + "/raffle"));
    }
}
