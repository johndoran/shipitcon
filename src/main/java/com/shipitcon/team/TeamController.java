package com.shipitcon.team;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/** {@code /team}: who can sign in, adding someone, setting a password (yours or anyone's), removing someone. */
@Controller
@RequestMapping("/team")
public class TeamController {

    private final Team team;

    public TeamController(Team team) {
        this.team = team;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails me, Model model) {
        model.addAttribute("people", team.everyone());
        model.addAttribute("me", me.getUsername());
        model.addAttribute("minPassword", TeamRules.MIN_PASSWORD);
        model.addAttribute("module", "team");
        return "team/list";
    }

    @PostMapping
    public String add(@RequestParam String username, @RequestParam(required = false) String displayName,
                      @RequestParam String password, RedirectAttributes redirect) {
        return done(team.add(username, displayName, password),
                "Added " + TeamRules.normaliseUsername(username) + ". Send them the password another way than you sent the username.",
                redirect);
    }

    @PostMapping("/{id}/password")
    public String setPassword(@PathVariable long id, @RequestParam String password, RedirectAttributes redirect) {
        return done(team.setPassword(id, password), "Password changed.", redirect);
    }

    @PostMapping("/{id}/delete")
    public String remove(@PathVariable long id, @AuthenticationPrincipal UserDetails me, RedirectAttributes redirect) {
        return done(team.remove(id, me.getUsername()), "Removed.", redirect);
    }

    private static String done(Optional<String> problem, String success, RedirectAttributes redirect) {
        problem.ifPresentOrElse(p -> redirect.addFlashAttribute("problem", p), () -> redirect.addFlashAttribute("flash", success));
        return "redirect:/team";
    }
}
