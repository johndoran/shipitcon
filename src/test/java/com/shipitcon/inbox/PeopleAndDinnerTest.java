package com.shipitcon.inbox;

import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Speaker;
import com.shipitcon.repository.DinnerGuestRepository;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.SpeakerDinnerRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who's on it, @tags and the inbox, and the speaker dinner, through the whole app. Signed in as john unless said. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "john")
class PeopleAndDinnerTest {

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;
    @Autowired TaskRepository tasks;
    @Autowired SpeakerRepository speakers;
    @Autowired SpeakerDinnerRepository dinners;
    @Autowired DinnerGuestRepository guests;
    @Autowired NotificationRepository inbox;
    @Autowired OrganiserRepository organisers;
    @Autowired Team team;

    Event event;
    Organiser john;
    Organiser tom;
    Organiser ea;

    @BeforeEach
    void setUp() {
        events.deleteAll();
        inbox.deleteAll();
        john = person("john", "John");
        tom = person("tom", "Tom");
        ea = person("ea", "EA");
        Event e = new Event();
        e.setName("ShipItCon Dublin 2027");
        e.setCity("Dublin");
        e.setStartsOn(LocalDate.of(2027, 9, 3));
        event = events.save(e);
    }

    private Organiser person(String username, String name) {
        team.add(username, name, "a-long-enough-password");
        return organisers.findByUsername(username).orElseThrow();
    }

    private String base() {
        return "/events/" + event.getId();
    }

    private static MockHttpServletRequestBuilder form(String url) {
        return post(url).with(csrf());
    }

    private List<String> messagesFor(Organiser who) {
        return inbox.findTop100ByRecipientIdOrderByCreatedAtDescIdDesc(who.getId()).stream().map(Notification::getMessage).toList();
    }

    private MockHttpServletRequestBuilder task(String title) {
        return form(base() + "/tasks/new").param("title", title).param("area", "VENUE").param("status", "TODO");
    }

    @Test
    void puttingSomeoneOnATaskTellsThemButNotWhoeverDidIt() throws Exception {
        mvc.perform(task("Book the venue").param("ownerId", String.valueOf(tom.getId()))).andExpect(redirectedUrl(base() + "/tasks"));
        mvc.perform(task("Order pens").param("ownerId", String.valueOf(john.getId())));

        assertThat(messagesFor(tom)).containsExactly("John put you on the task “Book the venue”");
        assertThat(messagesFor(john)).isEmpty();
    }

    @Test
    void reSavingWithTheSameOwnerAndTagsTellsNobodyAgain() throws Exception {
        mvc.perform(task("Book the venue").param("ownerId", String.valueOf(tom.getId())).param("notes", "@ea has the quote"));
        long id = tasks.findByEventId(event.getId(), Sort.unsorted()).get(0).getId();
        mvc.perform(form(base() + "/tasks/" + id).param("title", "Book the main venue").param("area", "VENUE").param("status", "DOING")
                .param("ownerId", String.valueOf(tom.getId())).param("notes", "@ea has the quote. Signed."));

        assertThat(messagesFor(tom)).hasSize(1);
        assertThat(messagesFor(ea)).hasSize(1);
    }

    @Test
    void tagsTellEachNewPersonOnceAndSkipWhoeverWroteItAndUnknownNames() throws Exception {
        mvc.perform(task("Book the venue").param("ownerId", String.valueOf(tom.getId()))
                .param("notes", "@tom and @ea, see the quote. @nobody @john"));

        assertThat(messagesFor(tom)).as("given it and tagged: hears once, as given").containsExactly("John put you on the task “Book the venue”");
        assertThat(messagesFor(ea)).containsExactly("John tagged you on the task “Book the venue”: “@tom and @ea, see the quote. @nobody @john”");
        assertThat(messagesFor(john)).isEmpty();
    }

    @Test
    void someoneNotOnTheTeamCanNotBePutOnIt() throws Exception {
        mvc.perform(task("Book the venue").param("ownerId", "999999")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Pick someone on the Team.")));
        mvc.perform(task("Book the venue").param("ownerId", "not-a-number")).andExpect(status().isOk());
        assertThat(tasks.findByEventId(event.getId(), Sort.unsorted())).isEmpty();
    }

    @Test
    void theFormOffersEveryoneOnTheTeam() throws Exception {
        mvc.perform(get(base() + "/speakers/new")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nobody yet")))
                .andExpect(content().string(containsString("@tom")));
    }

    @Test
    void theInboxShowsUnreadAndOpeningOneMarksItReadAndGoesToIt() throws Exception {
        mvc.perform(task("Book the venue").param("ownerId", String.valueOf(tom.getId())));
        Notification n = inbox.findTop100ByRecipientIdOrderByCreatedAtDescIdDesc(tom.getId()).get(0);
        long taskId = tasks.findByEventId(event.getId(), Sort.unsorted()).get(0).getId();

        mvc.perform(get("/inbox").with(user("tom"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Inbox (1)")))
                .andExpect(content().string(containsString("John put you on the task")));
        mvc.perform(form("/inbox/" + n.getId() + "/open")).andExpect(status().isNotFound());
        mvc.perform(form("/inbox/" + n.getId() + "/open").with(user("tom")))
                .andExpect(redirectedUrl(base() + "/tasks/" + taskId));
        assertThat(inbox.findById(n.getId()).orElseThrow().getReadAt()).isNotNull();
        mvc.perform(get("/inbox").with(user("tom"))).andExpect(content().string(containsString(">Inbox<")));
    }

    @Test
    void markAllRead() throws Exception {
        mvc.perform(task("One").param("ownerId", String.valueOf(tom.getId())));
        mvc.perform(task("Two").param("ownerId", String.valueOf(tom.getId())));
        mvc.perform(form("/inbox/read-all").with(user("tom"))).andExpect(redirectedUrl("/inbox"));
        assertThat(inbox.countByRecipientIdAndReadAtIsNull(tom.getId())).isZero();
    }

    @Test
    void theDinnerIsSetUpOnceAndWhoeverIsOnItHears() throws Exception {
        mvc.perform(get(base() + "/dinner")).andExpect(status().isOk()).andExpect(content().string(containsString("Set up the dinner")));
        mvc.perform(get(base() + "/dinner/details")).andExpect(status().isOk());

        mvc.perform(form(base() + "/dinner/details").param("venue", "Ember Grill").param("dinnerOn", "2027-09-02")
                        .param("startsAt", "19:30").param("tableFor", "8").param("status", "BOOKED")
                        .param("ownerId", String.valueOf(ea.getId())).param("notes", "@tom taxis please"))
                .andExpect(redirectedUrl(base() + "/dinner"));
        mvc.perform(form(base() + "/dinner/details").param("venue", "Ember Grill").param("dinnerOn", "2027-09-02")
                .param("status", "NUMBERS_CONFIRMED").param("ownerId", String.valueOf(ea.getId())).param("notes", "@tom taxis please"));

        assertThat(dinners.findAll()).singleElement().satisfies(d -> {
            assertThat(d.getStatus().name()).isEqualTo("NUMBERS_CONFIRMED");
            assertThat(d.getEvent().getId()).isEqualTo(event.getId());
        });
        assertThat(messagesFor(ea)).containsExactly("John put you on the speaker dinner");
        assertThat(messagesFor(tom)).hasSize(1);
        mvc.perform(get(base() + "/dinner")).andExpect(content().string(containsString("Ember Grill")));
        mvc.perform(get(base() + "/timeline")).andExpect(content().string(containsString("Speaker dinner at Ember Grill")));
        mvc.perform(get(base())).andExpect(status().isOk()).andExpect(content().string(containsString("Speaker dinner: 0 coming")));
    }

    @Test
    void everyConfirmedSpeakerIsAddedOnce() throws Exception {
        speakers.saveAll(List.of(speaker(event, "Ada Byrne", SpeakerStatus.CONFIRMED), speaker(event, "Ben Okafor", SpeakerStatus.INVITED)));

        mvc.perform(get(base() + "/dinner")).andExpect(content().string(containsString("1 confirmed speaker isn")));
        mvc.perform(form(base() + "/dinner/invite-speakers")).andExpect(redirectedUrl(base() + "/dinner"));
        mvc.perform(form(base() + "/dinner/invite-speakers"));

        assertThat(guests.findByEventId(event.getId(), Sort.unsorted())).singleElement().satisfies(g -> {
            assertThat(g.getName()).isEqualTo("Ada Byrne");
            assertThat(g.getSpeaker()).isNotNull();
        });
    }

    @Test
    void aGuestCanOnlyBeLinkedToThisEventsSpeakers() throws Exception {
        Event other = new Event();
        other.setName("ShipItCon Belfast 2027");
        other.setCity("Belfast");
        other.setStartsOn(LocalDate.of(2027, 6, 10));
        events.save(other);
        Speaker elsewhere = speakers.save(speaker(other, "Cara Nolan", SpeakerStatus.CONFIRMED));
        Speaker here = speakers.save(speaker(event, "Ada Byrne", SpeakerStatus.CONFIRMED));

        mvc.perform(form(base() + "/dinner/new").param("name", "Cara").param("role", "SPEAKER").param("rsvp", "INVITED")
                        .param("speakerId", String.valueOf(elsewhere.getId())))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Pick one of this event")));
        mvc.perform(form(base() + "/dinner/new").param("name", "Ada").param("role", "SPEAKER").param("rsvp", "YES")
                        .param("speakerId", String.valueOf(here.getId())).param("dietary", "Vegetarian"))
                .andExpect(redirectedUrl(base() + "/dinner"));

        mvc.perform(get(base() + "/dinner")).andExpect(content().string(containsString("Ada: Vegetarian")));
    }

    private static Speaker speaker(Event event, String name, SpeakerStatus status) {
        Speaker s = new Speaker();
        s.setEvent(event);
        s.setName(name);
        s.setStatus(status);
        return s;
    }
}
