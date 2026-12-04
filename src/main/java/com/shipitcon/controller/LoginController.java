package com.shipitcon.controller;

import com.shipitcon.team.Team;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Sign-in with a username and password. Says so when there's nobody to sign in as yet. */
@Controller
public class LoginController {

    private final Team team;

    public LoginController(Team team) {
        this.team = team;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("nobodyYet", team.isEmpty());
        return "login";
    }
}
