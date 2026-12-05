package com.shipitcon.config;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.BenefitStatus;
import com.shipitcon.domain.BudgetCategory;
import com.shipitcon.domain.DealStatus;
import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
import com.shipitcon.domain.PrizeStatus;
import com.shipitcon.domain.SlotKind;
import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.domain.NamedSponsorship;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.domain.SupplierCategory;
import com.shipitcon.domain.TaskStatus;
import com.shipitcon.domain.TicketType;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.BudgetLine;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.Partner;
import com.shipitcon.entity.RafflePrize;
import com.shipitcon.entity.ScheduleSlot;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.SponsorBenefit;
import com.shipitcon.entity.Supplier;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.AttendeeRepository;
import com.shipitcon.repository.BudgetLineRepository;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.PartnerRepository;
import com.shipitcon.repository.RafflePrizeRepository;
import com.shipitcon.repository.ScheduleSlotRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.repository.SponsorBenefitRepository;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.repository.SupplierRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.domain.DinnerStatus;
import com.shipitcon.domain.GuestRole;
import com.shipitcon.domain.Rsvp;
import com.shipitcon.entity.DinnerGuest;
import com.shipitcon.entity.SpeakerDinner;
import com.shipitcon.inbox.Notifications;
import com.shipitcon.repository.DinnerGuestRepository;
import com.shipitcon.repository.SpeakerDinnerRepository;
import com.shipitcon.service.RunUp;
import com.shipitcon.entity.RunUpStep;
import com.shipitcon.entity.RafflePrice;
import com.shipitcon.repository.RunUpStepRepository;
import com.shipitcon.repository.RafflePriceRepository;
import com.shipitcon.service.SponsorPackages;
import com.shipitcon.team.Organiser;
import com.shipitcon.team.OrganiserRepository;
import com.shipitcon.team.Team;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Local only: three organisers (john, ea, tom, password {@value #PASSWORD}), a made-up ShipItCon Dublin about nine
 * months out with something on every page (a speaker dinner and a few inbox lines for john included), and a ShipItCon Belfast earlier the same year, to show a year with two
 * events. Every name here is invented; none of it is real ShipItCon data.
 */
@Component
@Profile("local")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class DataSeeder implements ApplicationRunner {

    public static final String PASSWORD = "shipit-local";

    private final EventRepository events;
    private final TaskRepository tasks;
    private final SupplierRepository suppliers;
    private final SpeakerRepository speakers;
    private final ScheduleSlotRepository slots;
    private final BudgetLineRepository budget;
    private final SponsorRepository sponsors;
    private final AttendeeRepository attendees;
    private final PartnerRepository partners;
    private final RafflePrizeRepository prizes;
    private final SpeakerDinnerRepository dinners;
    private final SponsorBenefitRepository benefits;
    private final DinnerGuestRepository guests;
    private final Team team;
    private final OrganiserRepository organisers;
    private final Notifications notifications;
    private final Clock clock;
    private final RunUpStepRepository steps;
    private final RafflePriceRepository rafflePrices;

    public DataSeeder(EventRepository events, TaskRepository tasks, SupplierRepository suppliers, SpeakerRepository speakers,
                      ScheduleSlotRepository slots, BudgetLineRepository budget, SponsorRepository sponsors,
                      AttendeeRepository attendees, PartnerRepository partners, RafflePrizeRepository prizes,
                      SpeakerDinnerRepository dinners, DinnerGuestRepository guests, SponsorBenefitRepository benefits, Team team,
                      OrganiserRepository organisers, Notifications notifications, Clock clock,
                      RunUpStepRepository steps, RafflePriceRepository rafflePrices) {
        this.steps = steps;
        this.rafflePrices = rafflePrices;
        this.dinners = dinners;
        this.benefits = benefits;
        this.guests = guests;
        this.organisers = organisers;
        this.notifications = notifications;
        this.events = events;
        this.tasks = tasks;
        this.suppliers = suppliers;
        this.speakers = speakers;
        this.slots = slots;
        this.budget = budget;
        this.sponsors = sponsors;
        this.attendees = attendees;
        this.partners = partners;
        this.prizes = prizes;
        this.team = team;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (team.isEmpty()) {
            team.add("john", "John", PASSWORD, "john@example.com");
            team.add("ea", "EA", PASSWORD, "ea@example.com");
            team.add("tom", "Tom", PASSWORD, "tom@example.com");
        }
        if (events.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        Event event = new Event();
        event.setStartsOn(today.plusDays(270).with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)));
        event.setCity("Dublin");
        event.setName(Event.suggestedName("Dublin", event.getYear()));
        event.setTheme("Shipping, end to end");
        event.setCapacity(400);
        event.setTicketPrice(new BigDecimal("79"));
        event.setSpeakerTarget(10);
        events.save(event);

        // Sample split of the standard plan: speakers and the schedule to Tom, sponsors and the big calls to John, the rest to the EA
        List<RunUpStep> plan = steps.findAllByOrderByDaysBeforeDescIdAsc();
        plan.forEach(step -> step.setOwner(who(switch (step.getArea()) {
            case SPEAKERS, SCHEDULE -> "tom";
            case SPONSORS, GENERAL -> "john";
            default -> "ea";
        })));
        steps.saveAll(plan);
        RunUp standard = RunUp.of(plan);

        List<Task> runUp = standard.missingTasks(event, List.of());
        runUp.stream().filter(t -> t.getDueOn().isBefore(today)).forEach(t -> t.setStatus(TaskStatus.DONE));
        tasks.saveAll(runUp);
        rafflePrices.saveAll(List.of(rafflePrice(event, 1, "10"), rafflePrice(event, 3, "20")));
        Task late = task(event, "Confirm the venue's AV spec", Area.VENUE, "tom", today.minusDays(3));
        Task soon = task(event, "Draft the sponsorship prospectus", Area.SPONSORS, null, today.plusDays(5));
        tasks.saveAll(List.of(late, soon));

        suppliers.saveAll(List.of(
                supplier(event, "Harbour Hall (sample)", SupplierCategory.VENUE, DealStatus.QUOTED, 450, "18000",
                        "Holds 450 seated. Quote includes two breakout rooms."),
                supplier(event, "Old Mill Theatre (sample)", SupplierCategory.VENUE, DealStatus.SHORTLIST, 320, null, null),
                supplier(event, "Ember Grill (sample)", SupplierCategory.DINNER_VENUE, DealStatus.CONTACTED, 30, null,
                        "Ask for a set menu served by 19:30."),
                supplier(event, "Lantern Bar (sample)", SupplierCategory.AFTER_PARTY, DealStatus.SHORTLIST, 200, null,
                        "Check for a service charge on drinks."),
                supplier(event, "Clear Signal AV (sample)", SupplierCategory.AV, DealStatus.BOOKED, null, "4200", null)));

        Speaker ada = speaker(event, "Ada Byrne", "Example Cloud", "Deploying 400 times a day", SpeakerStatus.CONFIRMED, true, true, false);
        Speaker ben = speaker(event, "Ben Okafor", "Sample Systems", "On-call without the dread", SpeakerStatus.CONFIRMED, false, false, false);
        Speaker cara = speaker(event, "Cara Nolan", "Demo Labs", "Feature flags at scale", SpeakerStatus.SHORTLISTED, true, false, false);
        Speaker dev = speaker(event, "Dev Patel", null, null, SpeakerStatus.INVITED, true, false, false);
        Speaker eve = speaker(event, "Eve Murphy", "Placeholder Inc", null, SpeakerStatus.PROSPECT, false, false, false);
        speakers.saveAll(List.of(ada, ben, cara, dev, eve));

        LocalDate day = event.getStartsOn();
        slots.saveAll(List.of(
                slot(event, day, "08:30", "09:15", "Doors and registration", SlotKind.REGISTRATION, null, null),
                slot(event, day, "09:15", "10:00", "Opening keynote", SlotKind.KEYNOTE, null, ada),
                slot(event, day, "10:00", "10:40", "On-call without the dread", SlotKind.TALK, null, ben),
                slot(event, day, "10:30", "11:00", "Coffee", SlotKind.BREAK, null, null),
                slot(event, day, "11:00", "11:40", "Feature flags at scale", SlotKind.TALK, null, cara)));

        budget.saveAll(List.of(
                line(event, BudgetCategory.VENUE, "Venue hire", "18000", null, null),
                line(event, BudgetCategory.AV, "AV and streaming", "4200", "4200", "2100"),
                line(event, BudgetCategory.CATERING, "Lunch and coffee for 400", "9600", null, null),
                line(event, BudgetCategory.SPEAKERS, "Speaker flights and hotels", "6000", null, null),
                line(event, BudgetCategory.SWAG, "T-shirts and stickers", "3500", "3500", "0")));

        Sponsor headline = sponsor(event, "Example Cloud", SponsorTier.PLATINUM, SponsorStatus.PAID, "15000", "15000", "Pens, lanyards");
        Sponsor gold = sponsor(event, "Sample Systems", SponsorTier.GOLD, SponsorStatus.AGREED, "8000", null, null);
        Sponsor silver = sponsor(event, "Demo Labs", SponsorTier.COMMUNITY_PARTNER, SponsorStatus.CONTACTED, "4000", null, null);
        headline.setNamedSponsorship(NamedSponsorship.LUNCH_AND_LEARN);
        gold.setNamedSponsorship(NamedSponsorship.AFTER_PARTY);
        headline.setOwner(who("john"));
        gold.setOwner(who("tom"));
        sponsors.saveAll(List.of(headline, gold, silver));
        List<SponsorBenefit> headlinePackage = SponsorPackages.STARTING.missing(headline, List.of());
        headlinePackage.get(0).setStatus(BenefitStatus.DELIVERED);
        headlinePackage.get(1).setDueOn(today.minusDays(4));
        headlinePackage.get(1).setNotes("Draft is with their marketing team. @ea can you chase?");
        headlinePackage.get(2).setStatus(BenefitStatus.IN_PROGRESS);
        benefits.saveAll(headlinePackage);
        List<SponsorBenefit> goldPackage = SponsorPackages.STARTING.missing(gold, List.of());
        goldPackage.get(0).setStatus(BenefitStatus.DELIVERED);
        benefits.saveAll(goldPackage);

        partners.saveAll(List.of(
                partner(event, "Example Children's Charity (sample)", PartnerKind.CHARITY, OutreachStatus.AGREED,
                        "Stand in the foyer; raffle proceeds go to them", "john", null),
                partner(event, "Dublin Dev Meetup (sample)", PartnerKind.COMMUNITY, OutreachStatus.ASKED,
                        "Share the call for papers; ten community tickets", "tom", today.minusDays(2)),
                partner(event, "Tech Weekly (sample)", PartnerKind.MEDIA, OutreachStatus.TO_ASK,
                        "A mention in the newsletter", "ea", today.plusDays(20))));
        prizes.saveAll(List.of(
                prize(event, "Noise-cancelling headphones", "Example Cloud", PrizeStatus.RECEIVED, "300", "ea", null),
                prize(event, "Conference pass for next year", "ShipItCon", PrizeStatus.PROMISED, "79", "john", null),
                prize(event, "Dinner for two", "Ember Grill (sample)", PrizeStatus.ASKED, "120", "ea", today.minusDays(1)),
                prize(event, "Mechanical keyboard", "Sample Systems", PrizeStatus.TO_ASK, null, "tom", today.plusDays(10))));

        ada.setOwner(who("ea"));
        ben.setOwner(who("ea"));
        cara.setOwner(who("tom"));
        speakers.saveAll(List.of(ada, ben, cara));

        SpeakerDinner dinner = new SpeakerDinner();
        dinner.setEvent(event);
        dinner.setVenue("Ember Grill (sample)");
        dinner.setDinnerOn(event.getStartsOn().minusDays(1));
        dinner.setStartsAt(LocalTime.of(19, 30));
        dinner.setTableFor(8);
        dinner.setStatus(DinnerStatus.BOOKED);
        dinner.setOwner(who("ea"));
        dinner.setNotes("Set menu by 19:30. @tom can you sort the taxis back to the hotel?");
        dinners.save(dinner);
        guests.saveAll(List.of(
                guest(event, "Ada Byrne", GuestRole.SPEAKER, Rsvp.YES, ada, "Vegetarian"),
                guest(event, "Ada's partner", GuestRole.PLUS_ONE, Rsvp.YES, null, null),
                guest(event, "Ben Okafor", GuestRole.SPEAKER, Rsvp.INVITED, ben, "Coeliac"),
                guest(event, "John", GuestRole.ORGANISER, Rsvp.YES, null, null),
                guest(event, "Example Cloud CTO", GuestRole.SPONSOR, Rsvp.NO, null, null)));

        // A few inbox lines for john, made the way the app makes them.
        late.setNotes("Their spec sheet is from 2019. @john worth a call with their AV lead?");
        tasks.save(late);
        notifications.afterSave(event, late, Notifications.Before.NEW, late.describe(),
                "/events/" + event.getId() + "/tasks/" + late.getId(), "tom");
        soon.setOwner(who("john"));
        tasks.save(soon);
        notifications.afterSave(event, soon, Notifications.Before.NEW, soon.describe(),
                "/events/" + event.getId() + "/tasks/" + soon.getId(), "ea");

        Event belfast = new Event();
        belfast.setStartsOn(event.getStartsOn().minusDays(84).with(TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY)));
        belfast.setCity("Belfast");
        belfast.setName(Event.suggestedName("Belfast", belfast.getYear()));
        belfast.setCapacity(150);
        belfast.setTicketPrice(new BigDecimal("49"));
        belfast.setSpeakerTarget(5);
        events.save(belfast);
        tasks.saveAll(standard.missingTasks(belfast, List.of()).stream()
                .peek(t -> t.setStatus(t.getDueOn().isBefore(today) ? TaskStatus.DONE : TaskStatus.TODO)).toList());
        suppliers.save(supplier(belfast, "Riverside Loft (sample)", SupplierCategory.VENUE, DealStatus.BOOKED, 160, "6000", null));
        budget.save(line(belfast, BudgetCategory.VENUE, "Venue hire", "6000", "6000", "3000"));
        sponsors.save(sponsor(belfast, "Example Cloud", SponsorTier.GOLD, SponsorStatus.AGREED, "5000", null, null));

        String[] sizes = {"S", "M", "M", "L", "L", "XL", "M", "XXL"};
        String[] names = {"Aoife K.", "Brian L.", "Ciara M.", "Dónal N.", "Emma O.", "Fionn P.", "Gráinne Q.", "Hugh R."};
        for (int i = 0; i < names.length; i++) {
            Attendee a = new Attendee();
            a.setEvent(event);
            a.setName(names[i]);
            a.setTicketType(i == 0 ? TicketType.VOLUNTEER : TicketType.PAID);
            a.setTshirtSize(sizes[i]);
            a.setBadgePrinted(i < 6);
            attendees.save(a);
        }
    }

    private Organiser who(String username) {
        return username == null ? null : organisers.findByUsername(username).orElse(null);
    }

    private static DinnerGuest guest(Event event, String name, GuestRole role, Rsvp rsvp, Speaker speaker, String dietary) {
        DinnerGuest g = new DinnerGuest();
        g.setEvent(event);
        g.setName(name);
        g.setRole(role);
        g.setRsvp(rsvp);
        g.setSpeaker(speaker);
        g.setDietary(dietary);
        return g;
    }

    private Task task(Event event, String title, Area area, String owner, LocalDate due) {
        Task t = new Task();
        t.setEvent(event);
        t.setTitle(title);
        t.setArea(area);
        t.setOwner(who(owner));
        t.setDueOn(due);
        return t;
    }

    private Partner partner(Event event, String name, PartnerKind kind, OutreachStatus status, String involvement,
                                   String owner, LocalDate followUp) {
        Partner p = new Partner();
        p.setEvent(event);
        p.setName(name);
        p.setKind(kind);
        p.setStatus(status);
        p.setInvolvement(involvement);
        p.setOwner(who(owner));
        p.setFollowUpOn(followUp);
        return p;
    }

    private RafflePrize prize(Event event, String name, String donor, PrizeStatus status, String value,
                                     String owner, LocalDate followUp) {
        RafflePrize r = new RafflePrize();
        r.setEvent(event);
        r.setPrize(name);
        r.setDonor(donor);
        r.setStatus(status);
        r.setValue(money(value));
        r.setOwner(who(owner));
        r.setFollowUpOn(followUp);
        return r;
    }

    private static Supplier supplier(Event event, String name, SupplierCategory category, DealStatus status,
                                     Integer capacity, String quote, String notes) {
        Supplier s = new Supplier();
        s.setEvent(event);
        s.setName(name);
        s.setCategory(category);
        s.setStatus(status);
        s.setCapacity(capacity);
        s.setQuote(quote == null ? null : new BigDecimal(quote));
        s.setNotes(notes);
        return s;
    }

    private static Speaker speaker(Event event, String name, String company, String talk, SpeakerStatus status,
                                   boolean travel, boolean travelBooked, boolean hotelBooked) {
        Speaker s = new Speaker();
        s.setEvent(event);
        s.setName(name);
        s.setCompany(company);
        s.setTalkTitle(talk);
        s.setStatus(status);
        s.setTravelNeeded(travel);
        s.setTravelBooked(travelBooked);
        s.setHotelBooked(hotelBooked);
        return s;
    }

    private static ScheduleSlot slot(Event event, LocalDate day, String from, String to, String title, SlotKind kind,
                                     String room, Speaker speaker) {
        ScheduleSlot s = new ScheduleSlot();
        s.setEvent(event);
        s.setDate(day);
        s.setStartsAt(LocalTime.parse(from));
        s.setEndsAt(LocalTime.parse(to));
        s.setTitle(title);
        s.setKind(kind);
        s.setRoom(room);
        s.setSpeaker(speaker);
        return s;
    }

    private static BudgetLine line(Event event, BudgetCategory category, String description, String quoted,
                                   String committed, String paid) {
        BudgetLine l = new BudgetLine();
        l.setEvent(event);
        l.setCategory(category);
        l.setDescription(description);
        l.setQuoted(money(quoted));
        l.setCommitted(money(committed));
        l.setPaid(money(paid));
        return l;
    }

    private static Sponsor sponsor(Event event, String name, SponsorTier tier, SponsorStatus status, String amount,
                                   String paid, String merch) {
        Sponsor s = new Sponsor();
        s.setEvent(event);
        s.setName(name);
        s.setTier(tier);
        s.setStatus(status);
        s.setAmount(money(amount));
        s.setAmountPaid(money(paid));
        s.setMerch(merch);
        return s;
    }

    private static BigDecimal money(String value) {
        return value == null ? null : new BigDecimal(value);
    }

    private static RafflePrice rafflePrice(Event event, int lines, String price) {
        RafflePrice p = new RafflePrice();
        p.setEvent(event);
        p.setLines(lines);
        p.setPrice(new BigDecimal(price));
        return p;
    }
}
