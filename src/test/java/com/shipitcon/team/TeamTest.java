package com.shipitcon.team;

import com.shipitcon.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Organisers in the database: signing in, the Team page, and the first organiser from ADMIN_USERNAME. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TeamTest {

    static final String PASSWORD = "correct horse battery";

    @Autowired MockMvc mvc;
    @Autowired Team team;
    @Autowired OrganiserRepository organisers;
    @Autowired PasswordEncoder passwords;

    @BeforeEach
    void johnOnly() {
        organisers.deleteAll();
        assertThat(team.add("John", "John", PASSWORD)).isEmpty();
    }

    private String hash(String username) {
        return organisers.findByUsername(username).orElseThrow().getPasswordHash();
    }

    private long id(String username) {
        return organisers.findByUsername(username).orElseThrow().getId();
    }

    @Test
    void anOrganiserSignsInWhateverCaseTheyTypeTheirUsername() throws Exception {
        mvc.perform(formLogin("/login").user("john").password(PASSWORD)).andExpect(authenticated().withUsername("john"));
        mvc.perform(formLogin("/login").user(" JOHN ").password(PASSWORD)).andExpect(authenticated().withUsername("john"));
    }

    @Test
    void aWrongPasswordOrUnknownUserDoesnt() throws Exception {
        mvc.perform(formLogin("/login").user("john").password("wrong password")).andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("eve").password(PASSWORD)).andExpect(unauthenticated());
    }

    @Test
    void onlyAHashIsStored() {
        assertThat(organisers.findByUsername("john").orElseThrow().getPasswordHash()).startsWith("{bcrypt}").doesNotContain(PASSWORD);
    }

    @Test
    void theServiceRefusesDuplicatesAndShortPasswords() {
        assertThat(team.add("JOHN", "Another John", PASSWORD)).hasValue("Someone already has the username john.");
        assertThat(team.add("tom", "Tom", "short")).hasValue("At least 10 characters.");
        assertThat(team.add("tom smith", "Tom", PASSWORD)).isPresent();
        assertThat(organisers.count()).isEqualTo(1);
    }

    @Test
    @WithMockUser(username = "john")
    void someoneIsAddedGivenANewPasswordAndRemoved() throws Exception {
        mvc.perform(post("/team").with(csrf()).param("username", "Tom").param("displayName", "Tom").param("password", PASSWORD))
                .andExpect(redirectedUrl("/team")).andExpect(flash().attributeExists("flash"));
        assertThat(passwords.matches(PASSWORD, hash("tom"))).isTrue();

        mvc.perform(post("/team/" + id("tom") + "/password").with(csrf()).param("password", "a brand new one"))
                .andExpect(redirectedUrl("/team"));
        assertThat(passwords.matches(PASSWORD, hash("tom"))).isFalse();
        assertThat(passwords.matches("a brand new one", hash("tom"))).isTrue();

        mvc.perform(get("/team")).andExpect(status().isOk()).andExpect(content().string(containsString("Tom")));

        mvc.perform(post("/team/" + id("tom") + "/delete").with(csrf())).andExpect(redirectedUrl("/team"));
        assertThat(organisers.findByUsername("tom")).isEmpty();
    }

    @Test
    @WithMockUser(username = "john")
    void problemsAreShownAndNobodyRemovesThemselves() throws Exception {
        mvc.perform(post("/team").with(csrf()).param("username", "tom").param("password", "short"))
                .andExpect(flash().attribute("problem", "At least 10 characters."));
        mvc.perform(post("/team/" + id("john") + "/delete").with(csrf()))
                .andExpect(flash().attribute("problem", "You can't remove yourself."));
        assertThat(organisers.findByUsername("john")).isPresent();
    }

    @Test
    void theFirstOrganiserComesFromAdminSettingsOnlyWhileThereAreNone() throws Exception {
        new FirstOrganiser(team, new AppProperties("someone-else", "another password", null, null, null)).run(null);
        assertThat(organisers.findByUsername("someone-else")).isEmpty();

        organisers.deleteAll();
        new FirstOrganiser(team, new AppProperties(null, null, null, null, null)).run(null);
        assertThat(organisers.count()).isZero();
        mvc.perform(get("/login")).andExpect(content().string(containsString("Nobody can sign in yet")));

        new FirstOrganiser(team, new AppProperties(" Admin ", "first password here", " admin@phorest.com ", null, null)).run(null);
        mvc.perform(formLogin("/login").user("admin").password("first password here")).andExpect(authenticated());
        assertThat(organisers.findByUsername("admin").orElseThrow().getEmail()).isEqualTo("admin@phorest.com");
    }
}
