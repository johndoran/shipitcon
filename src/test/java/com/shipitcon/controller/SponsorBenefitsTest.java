package com.shipitcon.controller;

import com.shipitcon.domain.BenefitStatus;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.SponsorRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sponsor benefits through the whole app: the standard package, tracking each one, and staying inside the event. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "john")
class SponsorBenefitsTest {

    @org.springframework.beans.factory.annotation.Autowired com.shipitcon.repository.SponsorRepository sponsorRows;

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;
    @Autowired SponsorRepository sponsors;
    @Autowired SponsorBenefitRepository benefits;

    Event event;
    Sponsor gold;

    @BeforeEach
    void setUp() {
        events.deleteAll();
        event = event("ShipItCon Dublin 2027", "Dublin", LocalDate.of(2027, 9, 3));
        gold = sponsor(event, "Example Cloud", SponsorTier.GOLD, SponsorStatus.AGREED);
    }

    private Event event(String name, String city, LocalDate day) {
        Event e = new Event();
        e.setName(name);
        e.setCity(city);
        e.setStartsOn(day);
        return events.save(e);
    }

    private Sponsor sponsor(Event e, String name, SponsorTier tier, SponsorStatus status) {
        Sponsor s = new Sponsor();
        s.setEvent(e);
        s.setName(name);
        s.setTier(tier);
        s.setStatus(status);
        return sponsors.save(s);
    }

    private String base() {
        return "/events/" + event.getId();
    }

    private static MockHttpServletRequestBuilder form(String url) {
        return post(url).with(csrf());
    }

    private List<SponsorBenefit> goldBenefits() {
        return benefits.findBySponsorIdOrderByDueOnAscIdAsc(gold.getId());
    }

    @Test
    void theStandardPackageIsAddedOnceAndShowsOnTheSponsor() throws Exception {
        mvc.perform(get(base() + "/sponsors/" + gold.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Add the standard Gold package")));
        mvc.perform(form(base() + "/sponsors/" + gold.getId()).param("name", gold.getName()).param("tier", "GOLD")
                .param("namedSponsorship", "AFTER_PARTY").param("status", "AGREED"))
                .andExpect(redirectedUrl(base() + "/sponsors"));
        mvc.perform(get(base() + "/sponsors/" + gold.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Add the standard Gold + After party package")))
                .andExpect(content().string(containsString("Their package is: Logo on the website")));

        mvc.perform(form(base() + "/sponsors/" + gold.getId() + "/package"))
                .andExpect(redirectedUrl(base() + "/sponsors/" + gold.getId()));
        mvc.perform(form(base() + "/sponsors/" + gold.getId() + "/package"));

        assertThat(goldBenefits()).hasSize(7).allSatisfy(b -> assertThat(b.getEvent().getId()).isEqualTo(event.getId()));
        mvc.perform(get(base() + "/sponsors/" + gold.getId())).andExpect(content().string(containsString("2 free tickets")))
                .andExpect(content().string(containsString("Named on the after-party slide")));
        mvc.perform(get(base() + "/sponsors")).andExpect(content().string(containsString("0 of 7 delivered")))
                .andExpect(content().string(containsString("After party sponsor")))
                .andExpect(content().string(containsString("What each level gets")))
                .andExpect(content().string(containsString("Named sponsorships")));
        mvc.perform(form(base() + "/sponsors/" + gold.getId()).param("name", gold.getName()).param("tier", "GOLD")
                .param("namedSponsorship", "").param("status", "AGREED"));
        assertThat(sponsorRows.findById(gold.getId()).orElseThrow().getNamedSponsorship()).isNull();
    }

    @Test
    void aBenefitIsAddedTickedDeliveredAndShowsOnTheDashboardAndTimeline() throws Exception {
        mvc.perform(form(base() + "/benefits/new").param("sponsorId", String.valueOf(gold.getId()))
                        .param("what", "Logo on the stage backdrop").param("status", "TO_DO").param("dueOn", "2027-08-01"))
                .andExpect(redirectedUrl(base() + "/benefits"));
        SponsorBenefit b = goldBenefits().get(0);

        mvc.perform(get(base() + "/benefits")).andExpect(status().isOk()).andExpect(content().string(containsString("1 still to deliver")));
        mvc.perform(get(base())).andExpect(content().string(containsString("Sponsor benefits still to deliver: 1")));
        mvc.perform(get(base() + "/timeline")).andExpect(content().string(containsString("Example Cloud: Logo on the stage backdrop")));

        mvc.perform(form(base() + "/benefits/" + b.getId() + "/toggle")).andExpect(redirectedUrl(base() + "/benefits"));
        assertThat(benefits.findById(b.getId()).orElseThrow().getStatus()).isEqualTo(BenefitStatus.DELIVERED);
        mvc.perform(get(base() + "/benefits")).andExpect(content().string(containsString("0 still to deliver")));
    }

    @Test
    void aBenefitNeedsOneOfThisEventsSponsors() throws Exception {
        Sponsor elsewhere = sponsor(event("ShipItCon Belfast 2027", "Belfast", LocalDate.of(2027, 6, 10)),
                "Sample Systems", SponsorTier.GOLD, SponsorStatus.PAID);

        mvc.perform(form(base() + "/benefits/new").param("sponsorId", String.valueOf(elsewhere.getId()))
                        .param("what", "Stand").param("status", "TO_DO"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Pick one of this event")));
        mvc.perform(form(base() + "/benefits/new").param("sponsorId", "").param("what", "Stand").param("status", "TO_DO"))
                .andExpect(status().isOk());
        assertThat(benefits.findByEventId(event.getId(), Sort.unsorted())).isEmpty();
        assertThat(benefits.findByEventId(elsewhere.getEvent().getId(), Sort.unsorted())).isEmpty();
    }

    @Test
    void theNewFormPicksTheSponsorItCameFrom() throws Exception {
        mvc.perform(get(base() + "/benefits/new").param("sponsorId", String.valueOf(gold.getId())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"" + gold.getId() + "\" selected")));
    }

    @Test
    void deletingTheSponsorTakesItsBenefits() throws Exception {
        mvc.perform(form(base() + "/sponsors/" + gold.getId() + "/package"));
        mvc.perform(form(base() + "/sponsors/" + gold.getId() + "/delete")).andExpect(redirectedUrl(base() + "/sponsors"));
        assertThat(benefits.findByEventId(event.getId(), Sort.unsorted())).isEmpty();
    }
}
