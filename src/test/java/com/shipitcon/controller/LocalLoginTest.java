package com.shipitcon.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

/** With LOCAL_USERS and LOCAL_PASSWORD set (as the local profile does), those people sign in with a password. */
@SpringBootTest(properties = {"app.local-users=john, tom", "app.local-password=secret-for-tests"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LocalLoginTest {

    @Autowired MockMvc mvc;

    @Test
    void theFormIsShown() throws Exception {
        mvc.perform(get("/login")).andExpect(content().string(containsString("name=\"password\"")));
    }

    @Test
    void aListedUserSignsIn() throws Exception {
        mvc.perform(formLogin("/login").user("tom").password("secret-for-tests")).andExpect(authenticated().withUsername("tom"));
    }

    @Test
    void aWrongPasswordOrUnknownUserDoesnt() throws Exception {
        mvc.perform(formLogin("/login").user("tom").password("wrong")).andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(formLogin("/login").user("eve").password("secret-for-tests")).andExpect(unauthenticated());
    }
}
