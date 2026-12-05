package com.shipitcon.inbox;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

/** Emails on the Team page, emailed notifications, and the reminder emails, with a stand-in mail server. */
@SpringBootTest(properties = {"app.mail-from=hq@example.com", "app.base-url=https://hq.example/"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "john")
class EmailTest {

    @MockitoBean JavaMailSender mail;
    @Autowired MockMvc mvc;
    @Autowired Team team;
    @Autowired OrganiserRepository organisers;
    @Autowired EventRepository events;
    @Autowired TaskRepository tasks;
    @Autowired Clock clock;

    Organiser tom;
    Event event;

    @BeforeEach
    void setUp() {
        events.deleteAll();
        for (String name : List.of("john", "tom")) {
            if (organisers.findByUsername(name).isEmpty()) {
                team.add(name, name.substring(0, 1).toUpperCase() + name.substring(1), "a-long-enough-password");
            }
        }
        tom = organisers.findByUsername("tom").orElseThrow();
        tom.setEmail(null);
        organisers.save(tom);
        organisers.findAll().forEach(o -> {
            if (!o.getUsername().equals("tom")) {
                o.setEmail(null);
                organisers.save(o);
            }
        });
        Event e = new Event();
        e.setName("ShipItCon Dublin 2027");
        e.setCity("Dublin");
        e.setStartsOn(LocalDate.now(clock).plusDays(120));
        event = events.save(e);
        reset(mail);
    }

    private SimpleMailMessage lastEmail() {
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, atLeastOnce()).send(sent.capture());
        return sent.getValue();
    }

    @Test
    void anEmailIsSavedOnTheTeamPageAndABadOneIsNot() throws Exception {
        mvc.perform(post("/team/" + tom.getId() + "/email").param("email", " tom@phorest.com ").with(csrf()))
                .andExpect(redirectedUrl("/team")).andExpect(flash().attribute("flash", "Email saved."));
        assertThat(organisers.findById(tom.getId()).orElseThrow().getEmail()).isEqualTo("tom@phorest.com");
        mvc.perform(get("/team")).andExpect(content().string(containsString("value=\"tom@phorest.com\"")));

        mvc.perform(post("/team/" + tom.getId() + "/email").param("email", "tom at phorest").with(csrf()))
                .andExpect(flash().attribute("problem", "That doesn't look like an email address."));
        assertThat(organisers.findById(tom.getId()).orElseThrow().getEmail()).isEqualTo("tom@phorest.com");

        mvc.perform(post("/team/" + tom.getId() + "/email").param("email", "").with(csrf()))
                .andExpect(flash().attribute("flash", "Email removed."));
        assertThat(organisers.findById(tom.getId()).orElseThrow().getEmail()).isNull();

        mvc.perform(post("/team").param("username", "ea").param("displayName", "EA").param("password", "a-long-enough-password")
                .param("email", "ea@phorest.com").with(csrf())).andExpect(redirectedUrl("/team"));
        assertThat(organisers.findByUsername("ea").orElseThrow().getEmail()).isEqualTo("ea@phorest.com");
        organisers.delete(organisers.findByUsername("ea").orElseThrow());
    }

    @Test
    void beingPutOnSomethingIsEmailedWithALink() throws Exception {
        tom.setEmail("tom@phorest.com");
        organisers.save(tom);

        mvc.perform(post("/events/" + event.getId() + "/tasks/new").param("title", "Book the venue").param("area", "VENUE")
                .param("status", "TODO").param("ownerId", String.valueOf(tom.getId())).with(csrf()));

        SimpleMailMessage email = lastEmail();
        assertThat(email.getTo()).containsExactly("tom@phorest.com");
        assertThat(email.getFrom()).isEqualTo("hq@example.com");
        assertThat(email.getSubject()).isEqualTo("ShipItCon: John put you on the task “Book the venue”");
        assertThat(email.getText()).contains("Hi Tom,").contains("ShipItCon Dublin 2027")
                .containsPattern("https://hq\\.example/events/" + event.getId() + "/tasks/\\d+");
    }

    @Test
    void someoneWithNoEmailOnlyGetsTheInbox() throws Exception {
        mvc.perform(post("/events/" + event.getId() + "/tasks/new").param("title", "Book the venue").param("area", "VENUE")
                .param("status", "TODO").param("ownerId", String.valueOf(tom.getId())).with(csrf()));
        verify(mail, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void aMailServerFailureDoesntStopTheSave() throws Exception {
        tom.setEmail("tom@phorest.com");
        organisers.save(tom);
        doThrow(new MailSendException("down")).when(mail).send(any(SimpleMailMessage.class));

        mvc.perform(post("/events/" + event.getId() + "/tasks/new").param("title", "Still saved").param("area", "VENUE")
                .param("status", "TODO").param("ownerId", String.valueOf(tom.getId())).with(csrf()))
                .andExpect(redirectedUrl("/events/" + event.getId() + "/tasks"));
        assertThat(tasks.findByEventId(event.getId(), org.springframework.data.domain.Sort.unsorted()))
                .extracting(Task::getTitle).contains("Still saved");
    }

    @Test
    void sendRemindersNowEmailsWhatsLateAndDueToWhoeverItBelongsTo() throws Exception {
        tom.setEmail("tom@phorest.com");
        organisers.save(tom);
        LocalDate today = LocalDate.now(clock);
        tasks.saveAll(List.of(
                task("Invite keynote speakers", today.minusDays(2), tom),
                task("Book travel", today.plusDays(3), tom),
                task("Months away", today.plusDays(60), tom),
                task("Not Tom's", today.minusDays(1), null)));

        mvc.perform(post("/team/send-reminders").with(csrf()))
                .andExpect(redirectedUrl("/team")).andExpect(flash().attribute("flash", "Sent 1 reminder email."));

        SimpleMailMessage email = lastEmail();
        assertThat(email.getTo()).containsExactly("tom@phorest.com");
        assertThat(email.getSubject()).isEqualTo("ShipItCon: 1 late, 1 due this week");
        assertThat(email.getText()).contains("Invite keynote speakers").contains("Book travel")
                .doesNotContain("Months away").doesNotContain("Not Tom's");
    }

    private Task task(String title, LocalDate due, Organiser owner) {
        Task t = new Task();
        t.setEvent(event);
        t.setTitle(title);
        t.setDueOn(due);
        t.setOwner(owner);
        return t;
    }
}
