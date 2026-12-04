package com.shipitcon.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Signed out, everything but sign-in and the static files sends you to sign in. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccessTest {

    @Autowired MockMvc mvc;

    @Test
    void pagesNeedSignIn() throws Exception {
        for (String url : new String[]{"/", "/events", "/events/1", "/events/1/tasks", "/events/1/lessons", "/events/1/timeline", "/years/2027", "/team"}) {
            mvc.perform(get(url)).andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void postsNeedSignInAndACsrfToken() throws Exception {
        mvc.perform(post("/events/new").param("name", "x").param("startsOn", "2027-01-01")).andExpect(status().isForbidden());
        mvc.perform(post("/events/new").with(csrf()).param("name", "x").param("startsOn", "2027-01-01"))
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void theSignInPageHasAUsernameAndPasswordAndTheCsp() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"password\"")))
                .andExpect(content().string(not(containsString("Google"))))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
    }

    @Test
    void staticFilesAreOpen() throws Exception {
        mvc.perform(get("/css/style.css")).andExpect(status().isOk());
        mvc.perform(get("/js/app.js")).andExpect(status().isOk());
        mvc.perform(get("/favicon.svg")).andExpect(status().isOk());
    }
}
