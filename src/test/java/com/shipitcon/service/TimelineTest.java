package com.shipitcon.service;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.OutreachStatus;
import com.shipitcon.domain.PartnerKind;
import com.shipitcon.domain.PrizeStatus;
import com.shipitcon.domain.TaskStatus;
import com.shipitcon.entity.Event;
import com.shipitcon.entity.SpeakerDinner;
import com.shipitcon.entity.Task;
import com.shipitcon.team.Organiser;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TimelineTest {

    static final LocalDate TODAY = LocalDate.of(2027, 5, 10);

    static Event event(LocalDate starts, LocalDate ends) {
        Event e = new Event();
        e.setName("ShipItCon Dublin 2027");
        e.setCity("Dublin");
        e.setStartsOn(starts);
        e.setEndsOn(ends);
        return e;
    }

    static Task task(String title, LocalDate due, TaskStatus status) {
        Task t = new Task();
        t.setTitle(title);
        t.setArea(Area.VENUE);
        t.setDueOn(due);
        t.setStatus(status);
        return t;
    }

    @Test
    void everythingDatedIsInDateOrderAndTheEventComesFirstOnItsDay() {
        LocalDate day = LocalDate.of(2027, 9, 3);
        Timeline t = Timeline.of(event(day, null), TODAY,
                List.of(task("Run sheet", day, TaskStatus.TODO), task("Book venue", LocalDate.of(2027, 1, 5), TaskStatus.DONE)),
                List.of(OutreachTest.partner(PartnerKind.CHARITY, OutreachStatus.ASKED, LocalDate.of(2027, 6, 1), null)),
                List.of(OutreachTest.prize(PrizeStatus.PROMISED, null, LocalDate.of(2027, 8, 1))));

        assertThat(t.entries()).extracting(Timeline.Entry::kind).containsExactly(
                Timeline.Kind.TASK, Timeline.Kind.PARTNER, Timeline.Kind.PRIZE, Timeline.Kind.EVENT, Timeline.Kind.TASK);
        assertThat(t.entries().get(3).title()).isEqualTo("ShipItCon Dublin 2027");
        assertThat(t.entries().get(3).path()).isEmpty();
    }

    @Test
    void lateIsNotDoneAndBeforeTodayDoneIsSettled() {
        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY,
                List.of(task("Late", TODAY.minusDays(1), TaskStatus.TODO),
                        task("Due today", TODAY, TaskStatus.TODO),
                        task("Done early", TODAY.minusDays(5), TaskStatus.DONE)),
                List.of(OutreachTest.partner(PartnerKind.MEDIA, OutreachStatus.DECLINED, TODAY.minusDays(9), null)),
                List.of(OutreachTest.prize(PrizeStatus.ASKED, null, TODAY.minusDays(2))));

        assertThat(t.entries()).filteredOn(Timeline.Entry::late).extracting(Timeline.Entry::title)
                .containsExactlyInAnyOrder("Late", "Raffle prize: Prize ASKED (Asked)");
        assertThat(t.entries()).filteredOn(Timeline.Entry::done).hasSize(2);
        assertThat(t.late()).isEqualTo(2);
        assertThat(t.open()).isEqualTo(3);
    }

    @Test
    void undatedThingsAreCountedNotShown() {
        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY,
                List.of(task("Someday", null, TaskStatus.TODO)),
                List.of(OutreachTest.partner(PartnerKind.MEDIA, OutreachStatus.TO_ASK, null, null)),
                List.of(OutreachTest.prize(PrizeStatus.TO_ASK, null, null)));

        assertThat(t.undated()).isEqualTo(3);
        assertThat(t.entries()).singleElement().satisfies(e -> assertThat(e.kind()).isEqualTo(Timeline.Kind.EVENT));
    }

    @Test
    void aTwoDayEventHasAStartAndAnEndAndIsDoneOnceOver() {
        Timeline t = Timeline.of(event(LocalDate.of(2027, 5, 1), LocalDate.of(2027, 5, 2)), TODAY, List.of(), List.of(), List.of());

        assertThat(t.entries()).extracting(Timeline.Entry::title)
                .containsExactly("ShipItCon Dublin 2027 starts", "ShipItCon Dublin 2027 ends");
        assertThat(t.entries()).allMatch(Timeline.Entry::done).noneMatch(Timeline.Entry::late);
    }

    @Test
    void monthsGroupEntriesHideDoneOnRequestAndMarkToday() {
        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY,
                List.of(task("Early May", LocalDate.of(2027, 5, 2), TaskStatus.DONE),
                        task("Mid May", LocalDate.of(2027, 5, 20), TaskStatus.TODO),
                        task("April", LocalDate.of(2027, 4, 2), TaskStatus.DONE)),
                List.of(), List.of());

        List<Timeline.Month> all = t.months(TODAY, false);
        assertThat(all).extracting(Timeline.Month::month)
                .containsExactly(YearMonth.of(2027, 4), YearMonth.of(2027, 5), YearMonth.of(2027, 9));
        assertThat(all.get(0).todayAt()).isEqualTo(-1);
        assertThat(all.get(1).todayAt()).isEqualTo(1);

        List<Timeline.Month> open = t.months(TODAY, true);
        assertThat(open).extracting(Timeline.Month::month).containsExactly(YearMonth.of(2027, 5), YearMonth.of(2027, 9));
        assertThat(open.get(0).entries()).extracting(Timeline.Entry::title).containsExactly("Mid May");
        assertThat(open.get(0).todayAt()).isZero();
    }

    @Test
    void todayAfterEveryEntryInItsMonthIsAtTheEnd() {
        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY,
                List.of(task("Early May", LocalDate.of(2027, 5, 2), TaskStatus.TODO)), List.of(), List.of());

        assertThat(t.months(TODAY, false).get(0).todayAt()).isEqualTo(1);
    }

    @Test
    void theSpeakerDinnerIsADateInTheDiaryWithItsOwnerNamed() {
        SpeakerDinner dinner = new SpeakerDinner();
        dinner.setVenue("Ember Grill");
        dinner.setDinnerOn(LocalDate.of(2027, 9, 2));
        Organiser ea = new Organiser();
        ea.setDisplayName("EA");
        dinner.setOwner(ea);
        Task owned = task("Book the venue", LocalDate.of(2027, 9, 2), TaskStatus.TODO);
        owned.setOwner(ea);

        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY, List.of(owned), List.of(), List.of(), dinner);

        assertThat(t.entries()).extracting(Timeline.Entry::kind)
                .containsExactly(Timeline.Kind.DINNER, Timeline.Kind.TASK, Timeline.Kind.EVENT);
        assertThat(t.entries().get(0).title()).isEqualTo("Speaker dinner at Ember Grill");
        assertThat(t.entries()).extracting(Timeline.Entry::owner).containsExactly("EA", "EA", null);
        assertThat(t.open()).as("the dinner is a date, not a to-do").isEqualTo(1);
        assertThat(t.months(TODAY, true).get(0).entries()).hasSize(3);
    }

    @Test
    void aDinnerWithNoDateIsNotOnIt() {
        SpeakerDinner dinner = new SpeakerDinner();
        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY, List.of(), List.of(), List.of(), dinner);
        assertThat(t.entries()).extracting(Timeline.Entry::kind).containsExactly(Timeline.Kind.EVENT);
    }

    @Test
    void sponsorBenefitsAreOnItOnlyOnceTheSponsorHasSaidYes() {
        var agreed = BenefitSummaryTest.sponsor(1, com.shipitcon.domain.SponsorStatus.AGREED);
        var prospect = BenefitSummaryTest.sponsor(2, com.shipitcon.domain.SponsorStatus.PROSPECT);
        var late = BenefitSummaryTest.benefit(agreed, com.shipitcon.domain.BenefitStatus.TO_DO, TODAY.minusDays(1));
        var notYet = BenefitSummaryTest.benefit(prospect, com.shipitcon.domain.BenefitStatus.TO_DO, TODAY.plusDays(1));
        var undated = BenefitSummaryTest.benefit(agreed, com.shipitcon.domain.BenefitStatus.TO_DO, null);

        Timeline t = Timeline.of(event(LocalDate.of(2027, 9, 3), null), TODAY, List.of(), List.of(), List.of(), null,
                List.of(late, notYet, undated));

        assertThat(t.entries()).extracting(Timeline.Entry::kind).containsExactly(Timeline.Kind.BENEFIT, Timeline.Kind.EVENT);
        assertThat(t.entries().get(0).title()).isEqualTo("Example Cloud: Stand");
        assertThat(t.entries().get(0).late()).isTrue();
        assertThat(t.undated()).isEqualTo(1);
    }
}
