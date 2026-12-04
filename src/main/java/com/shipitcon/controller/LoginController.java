package com.shipitcon.controller;

import com.shipitcon.config.SecurityConfig.LocalLogins;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Sign-in: a Google button when Google is set up, a username and password when local logins are. */
@Controller
public class LoginController {

    private final ObjectProvider<ClientRegistrationRepository> google;
    private final LocalLogins localLogins;

    public LoginController(ObjectProvider<ClientRegistrationRepository> google, LocalLogins localLogins) {
        this.google = google;
        this.localLogins = localLogins;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("googleOn", google.getIfAvailable() != null);
        model.addAttribute("localOn", localLogins.enabled());
        return "login";
    }
}
