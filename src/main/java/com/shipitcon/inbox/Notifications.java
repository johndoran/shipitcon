package com.shipitcon.inbox;

import com.shipitcon.entity.Event;
import com.shipitcon.entity.HasNotes;
import com.shipitcon.entity.Owned;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Telling people. Two things put a line in someone's inbox, never their own doing:
 * <ul>
 * <li><b>Given</b>: they became the one on it ("Who's on it" changed to them).</li>
 * <li><b>Tagged</b>: an @username of theirs appeared in the notes. Someone given it and tagged in the same save
 * hears once, as given.</li>
 * </ul>
 * Tags of usernames nobody has are ignored. Each line is also emailed to them when email is set up ({@link Mailer}).
 */
@Service
public class Notifications {

    /** What a row looked like before the form was saved: who was on it, and its notes. */
    public record Before(Long ownerId, String notes) {

        public static final Before NEW = new Before(null, null);

        public static Before of(Object item) {
            Long owner = item instanceof Owned o && o.getOwner() != null ? o.getOwner().getId() : null;
            String notes = item instanceof HasNotes n ? n.getNotes() : null;
            return new Before(owner, notes);
        }
    }

    private final NotificationRepository repository;
    private final OrganiserRepository organisers;
    private final Clock clock;
    private final Mailer mailer;

    public Notifications(NotificationRepository repository, OrganiserRepository organisers, Clock clock, Mailer mailer) {
        this.repository = repository;
        this.organisers = organisers;
        this.clock = clock;
        this.mailer = mailer;
    }

    /**
     * After a save: tell whoever was given it, and whoever was newly tagged.
     *
     * @param what  how the inbox names it, e.g. "the task “Book the venue”"
     * @param link  where it's edited, starting with "/"
     * @param actor the username of whoever saved it, or null
     */
    @Transactional
    public void afterSave(Event event, Object item, Before before, String what, String link, String actor) {
        Optional<Organiser> by = actor == null ? Optional.empty() : organisers.findByUsername(actor);
        String byName = by.map(Organiser::getDisplayName).orElse(actor == null ? "Someone" : actor);
        Set<Long> told = new HashSet<>();
        if (item instanceof Owned owned && owned.getOwner() != null
                && !Objects.equals(owned.getOwner().getId(), before.ownerId())
                && !owned.getOwner().getUsername().equals(actor)) {
            send(owned.getOwner(), event, byName, byName + " put you on " + what, link);
            told.add(owned.getOwner().getId());
        }
        if (item instanceof HasNotes noted) {
            for (String username : Mentions.added(before.notes(), noted.getNotes())) {
                if (username.equals(actor)) {
                    continue;
                }
                organisers.findByUsername(username)
                        .filter(o -> told.add(o.getId()))
                        .ifPresent(o -> send(o, event, byName,
                                byName + " tagged you on " + what + ": “" + excerpt(noted.getNotes(), username) + "”", link));
            }
        }
    }

    private void send(Organiser to, Event event, String byName, String text, String link) {
        Notification n = new Notification();
        n.setRecipient(to);
        n.setEvent(event);
        n.setByName(byName);
        n.setMessage(text.length() > 500 ? text.substring(0, 499) + "…" : text);
        n.setLink(link);
        n.setCreatedAt(LocalDateTime.now(clock));
        repository.save(n);
        String url = mailer.link(link);
        mailer.send(to, "ShipItCon: " + n.getMessage(), "Hi " + to.getDisplayName() + ",\n\n" + n.getMessage()
                + (event == null ? "" : "\n(" + event.getName() + ")") + (url == null ? "" : "\n\n" + url) + "\n");
    }

    /** The words around the tag, at most 120 characters, so the inbox line says what it's about. */
    static String excerpt(String notes, String username) {
        String flat = notes.replaceAll("\\s+", " ").trim();
        int at = flat.toLowerCase(java.util.Locale.ROOT).indexOf("@" + username);
        if (flat.length() <= 120) {
            return flat;
        }
        int start = Math.max(0, Math.min(at - 40, flat.length() - 120));
        String cut = flat.substring(start, Math.min(flat.length(), start + 120)).trim();
        return (start > 0 ? "…" : "") + cut + (start + 120 < flat.length() ? "…" : "");
    }

    @Transactional(readOnly = true)
    public List<Notification> inbox(Organiser who) {
        return repository.findTop100ByRecipientIdOrderByCreatedAtDescIdDesc(who.getId());
    }

    @Transactional(readOnly = true)
    public long unread(Organiser who) {
        return repository.countByRecipientIdAndReadAtIsNull(who.getId());
    }

    /** Marks it read and returns where it points; empty if it isn't theirs. */
    @Transactional
    public Optional<String> open(Organiser who, long id) {
        return repository.findByIdAndRecipientId(id, who.getId()).map(n -> {
            if (n.getReadAt() == null) {
                n.setReadAt(LocalDateTime.now(clock));
            }
            return n.getLink() != null && n.getLink().startsWith("/") && !n.getLink().startsWith("//") ? n.getLink() : "/inbox";
        });
    }

    @Transactional
    public void readAll(Organiser who) {
        repository.markAllRead(who.getId(), LocalDateTime.now(clock));
    }
}
