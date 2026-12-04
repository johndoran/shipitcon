package com.shipitcon.config;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.BudgetCategory;
import com.shipitcon.domain.DealStatus;
import com.shipitcon.domain.SlotKind;
import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.domain.SponsorStatus;
import com.shipitcon.domain.SponsorTier;
import com.shipitcon.domain.SupplierCategory;
import com.shipitcon.domain.TaskStatus;
import com.shipitcon.domain.TicketType;
import com.shipitcon.entity.Attendee;
import com.shipitcon.entity.BudgetLine;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.ScheduleSlot;
import com.shipitcon.entity.Speaker;
import com.shipitcon.entity.Sponsor;
import com.shipitcon.entity.Supplier;
import com.shipitcon.entity.Task;
import com.shipitcon.repository.AttendeeRepository;
import com.shipitcon.repository.BudgetLineRepository;
import com.shipitcon.repository.EventRepository;
import com.shipitcon.repository.ScheduleSlotRepository;
import com.shipitcon.repository.SpeakerRepository;
import com.shipitcon.repository.SponsorRepository;
import com.shipitcon.repository.SupplierRepository;
import com.shipitcon.repository.TaskRepository;
import com.shipitcon.service.RunUp;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * Local only: a made-up edition about nine months out, with something on every page.
 * Every name here is invented; none of it is real ShipItCon data.
 */
@Component
@Profile("local")
public class DataSeeder implements ApplicationRunner {

    private final EventRepository events;
    private final TaskRepository tasks;
    private final SupplierRepository suppliers;
    private final SpeakerRepository speakers;
    private final ScheduleSlotRepository slots;
    private final BudgetLineRepository budget;
    private final SponsorRepository sponsors;
    private final AttendeeRepository attendees;
    private final Clock clock;

    public DataSeeder(EventRepository events, TaskRepository tasks, SupplierRepository suppliers, SpeakerRepository speakers,
                      ScheduleSlotRepository slots, BudgetLineRepository budget, SponsorRepository sponsors,
                      AttendeeRepository attendees, Clock clock) {
        this.events = events;
        this.tasks = tasks;
        this.suppliers = suppliers;
        this.speakers = speakers;
        this.slots = slots;
        this.budget = budget;
        this.sponsors = sponsors;
        this.attendees = attendees;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (events.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        Event event = new Event();
        event.setName("ShipItCon " + today.plusDays(270).getYear());
        event.setStartsOn(today.plusDays(270).with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)));
        event.setCity("Dublin");
        event.setTheme("Shipping, end to end");
        event.setCapacity(400);
        event.setTicketPrice(new BigDecimal("79"));
        event.setSpeakerTarget(10);
        events.save(event);

        List<Task> runUp = RunUp.missingTasks(event, List.of());
        runUp.stream().filter(t -> t.getDueOn().isBefore(today)).forEach(t -> t.setStatus(TaskStatus.DONE));
        runUp.get(0).setOwner("John");
        runUp.get(1).setOwner("Tom");
        tasks.saveAll(runUp);
        Task late = task(event, "Confirm the venue's AV spec", Area.VENUE, "Tom", today.minusDays(3));
        Task soon = task(event, "Draft the sponsorship prospectus", Area.SPONSORS, "John", today.plusDays(5));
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

        sponsors.saveAll(List.of(
                sponsor(event, "Example Cloud", SponsorTier.HEADLINE, SponsorStatus.PAID, "15000", "15000", "Pens, lanyards"),
                sponsor(event, "Sample Systems", SponsorTier.GOLD, SponsorStatus.AGREED, "8000", null, null),
                sponsor(event, "Demo Labs", SponsorTier.SILVER, SponsorStatus.CONTACTED, "4000", null, null)));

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

    private static Task task(Event event, String title, Area area, String owner, LocalDate due) {
        Task t = new Task();
        t.setEvent(event);
        t.setTitle(title);
        t.setArea(area);
        t.setOwner(owner);
        t.setDueOn(due);
        return t;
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
}
