package com.shipitcon.controller;

import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.PackageBenefit;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.PackageBenefitRepository;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.service.PackageCatalogue;
import com.shipitcon.service.SponsorPackages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The Sponsor packages page: editing what each level and named sponsorship gets, and sponsors picking it up. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "john")
class SponsorPackagesPageTest {

    @Autowired MockMvc mvc;
    @Autowired EventRepository events;
    @Autowired SponsorRepository sponsors;
    @Autowired SponsorBenefitRepository benefits;
    @Autowired PackageBenefitRepository lines;
    @Autowired PackageCatalogue catalogue;

    Event event;
    Sponsor gold;

    @BeforeEach
    void setUp() {
        events.deleteAll();
        Event e = new Event();
        e.setName("ShipItCon Dublin 2027");
        e.setCity("Dublin");
        e.setStartsOn(LocalDate.of(2027, 9, 3));
        event = events.save(e);
        Sponsor s = new Sponsor();
        s.setEvent(event);
        s.setName("Example Cloud");
        s.setTier(SponsorTier.GOLD);
        s.setStatus(SponsorStatus.AGREED);
        gold = sponsors.save(s);
    }

    /** Other suites expect the starting packages; put them back the way changeset 007 left them. */
    @AfterEach
    void restoreTheStartingPackages() {
        lines.deleteAll();
        List<PackageBenefit> rows = new ArrayList<>();
        for (SponsorTier t : SponsorTier.values()) {
            SponsorPackages.STARTING.standard(t).forEach(b -> rows.add(line(t, null, b)));
        }
        for (NamedSponsorship n : NamedSponsorship.values()) {
            SponsorPackages.STARTING.named(n).forEach(b -> rows.add(line(null, n, b)));
        }
        lines.saveAll(rows);
    }

    private static PackageBenefit line(SponsorTier t, NamedSponsorship n, SponsorPackages.Benefit b) {
        PackageBenefit l = new PackageBenefit();
        l.setTier(t);
        l.setNamedSponsorship(n);
        l.setWhat(b.what());
        l.setDaysBefore(b.daysBefore());
        return l;
    }

    private String base() {
        return "/events/" + event.getId();
    }

    private static MockHttpServletRequestBuilder form(String url) {
        return post(url).with(csrf());
    }

    @Test
    void theChangesetSeedsTheStartingPackages() {
        assertThat(catalogue.current()).isEqualTo(SponsorPackages.STARTING);
    }

    @Test
    void anAddedBenefitShowsOnTheSponsorsPageAndInTheirPackage() throws Exception {
        mvc.perform(get(base() + "/packages")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Lunch and Learn at their stand over lunch")))
                .andExpect(content().string(containsString("60 days before")));
        mvc.perform(get(base() + "/packages/new").param("tier", "GOLD"))
                .andExpect(content().string(containsString("<option value=\"GOLD\" selected=\"selected\">")));

        mvc.perform(form(base() + "/packages/new").param("what", "Logo on the lanyards").param("tier", "GOLD")
                .param("namedSponsorship", "").param("daysBefore", "45")).andExpect(redirectedUrl(base() + "/packages"));

        mvc.perform(get(base() + "/sponsors")).andExpect(content().string(containsString("Logo on the lanyards")));
        mvc.perform(form(base() + "/sponsors/" + gold.getId() + "/package"));
        assertThat(benefits.findBySponsorIdOrderByDueOnAscIdAsc(gold.getId()))
                .filteredOn(b -> b.getWhat().equals("Logo on the lanyards")).singleElement()
                .satisfies(b -> assertThat(b.getDueOn()).isEqualTo(LocalDate.of(2027, 7, 20)));
    }

    @Test
    void editingOrDeletingALineLeavesWhatASponsorWasAlreadyGiven() throws Exception {
        mvc.perform(form(base() + "/sponsors/" + gold.getId() + "/package"));
        PackageBenefit social = lines.findAllByOrderByIdAsc().stream()
                .filter(l -> l.getTier() == SponsorTier.GOLD && l.getWhat().equals("Thank-you post on social media"))
                .findFirst().orElseThrow();

        mvc.perform(form(base() + "/packages/" + social.getId()).param("what", "Two thank-you posts").param("tier", "GOLD")
                .param("namedSponsorship", "").param("daysBefore", "30")).andExpect(redirectedUrl(base() + "/packages"));
        PackageBenefit stand = lines.findAllByOrderByIdAsc().stream()
                .filter(l -> l.getTier() == SponsorTier.GOLD && l.getWhat().equals("2 free tickets")).findFirst().orElseThrow();
        mvc.perform(form(base() + "/packages/" + stand.getId() + "/delete")).andExpect(redirectedUrl(base() + "/packages"));

        assertThat(benefits.findBySponsorIdOrderByDueOnAscIdAsc(gold.getId())).extracting(b -> b.getWhat())
                .contains("Thank-you post on social media", "2 free tickets").doesNotContain("Two thank-you posts");
        mvc.perform(get(base() + "/sponsors")).andExpect(content().string(containsString("Two thank-you posts")));
        assertThat(catalogue.current().standard(SponsorTier.GOLD)).extracting(SponsorPackages.Benefit::what)
                .doesNotContain("Thank-you post on social media", "2 free tickets");
    }

    @Test
    void aLineNeedsExactlyOneLevelOrNamedSponsorship() throws Exception {
        long before = lines.count();
        mvc.perform(form(base() + "/packages/new").param("what", "Both").param("tier", "GOLD")
                        .param("namedSponsorship", "HOSPITALITY").param("daysBefore", "7"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Pick a level or a named sponsorship")));
        mvc.perform(form(base() + "/packages/new").param("what", "Neither").param("tier", "")
                        .param("namedSponsorship", "").param("daysBefore", "7"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Pick a level or a named sponsorship")));
        mvc.perform(form(base() + "/packages/new").param("what", "Too early").param("tier", "GOLD")
                        .param("namedSponsorship", "").param("daysBefore", "-1"))
                .andExpect(status().isOk());
        assertThat(lines.count()).isEqualTo(before);
    }
}
