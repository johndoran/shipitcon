package com.shipitcon.team;

import com.shipitcon.inbox.Mailer;
import com.shipitcon.inbox.ReminderJob;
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
    private final Mailer mailer;
    private final ReminderJob reminders;

    public TeamController(Team team, Mailer mailer, ReminderJob reminders) {
        this.team = team;
        this.mailer = mailer;
        this.reminders = reminders;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal UserDetails me, Model model) {
        model.addAttribute("people", team.everyone());
        model.addAttribute("me", me.getUsername());
        model.addAttribute("minPassword", TeamRules.MIN_PASSWORD);
        model.addAttribute("module", "team");
        model.addAttribute("emailReady", mailer.isReady());
        return "team/list";
    }

    @PostMapping
    public String add(@RequestParam String username, @RequestParam(required = false) String displayName,
                      @RequestParam String password, @RequestParam(required = false) String email,
                      RedirectAttributes redirect) {
        return done(team.add(username, displayName, password, email),
                "Added " + TeamRules.normaliseUsername(username) + ". Send them the password another way than you sent the username.",
                redirect);
    }

    @PostMapping("/{id}/password")
    public String setPassword(@PathVariable long id, @RequestParam String password, RedirectAttributes redirect) {
        return done(team.setPassword(id, password), "Password changed.", redirect);
    }

    @PostMapping("/{id}/email")
    public String setEmail(@PathVariable long id, @RequestParam(required = false) String email, RedirectAttributes redirect) {
        return done(team.setEmail(id, email), email == null || email.isBlank() ? "Email removed." : "Email saved.", redirect);
    }

    /** Sends everyone their reminders now, the same email the weekday-morning run sends. */
    @PostMapping("/send-reminders")
    public String sendReminders(RedirectAttributes redirect) {
        if (!mailer.isReady()) {
            redirect.addFlashAttribute("problem", "Email isn't set up yet, so nothing was sent.");
            return "redirect:/team";
        }
        int sent = reminders.sendAll();
        redirect.addFlashAttribute("flash", sent == 0 ? "Nobody has anything due, so no emails went out."
                : (sent == 1 ? "Sent 1 reminder email." : "Sent " + sent + " reminder emails."));
        return "redirect:/team";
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
