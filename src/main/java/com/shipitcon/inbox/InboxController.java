package com.shipitcon.inbox;

import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

/** {@code /inbox}: what you were put on or tagged in, newest first. Opening a line marks it read. */
@Controller
public class InboxController {

    private final Notifications notifications;
    private final OrganiserRepository organisers;

    public InboxController(Notifications notifications, OrganiserRepository organisers) {
        this.notifications = notifications;
        this.organisers = organisers;
    }

    @GetMapping("/inbox")
    public String inbox(@AuthenticationPrincipal UserDetails me, Model model) {
        Optional<Organiser> who = organisers.findByUsername(me.getUsername());
        model.addAttribute("notifications", who.map(notifications::inbox).orElse(List.of()));
        model.addAttribute("module", "inbox");
        return "inbox";
    }

    @PostMapping("/inbox/{id}/open")
    public String open(@AuthenticationPrincipal UserDetails me, @PathVariable long id) {
        Organiser who = organisers.findByUsername(me.getUsername()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return "redirect:" + notifications.open(who, id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping("/inbox/read-all")
    public String readAll(@AuthenticationPrincipal UserDetails me) {
        organisers.findByUsername(me.getUsername()).ifPresent(notifications::readAll);
        return "redirect:/inbox";
    }
}
