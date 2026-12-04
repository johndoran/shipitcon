package com.shipitcon.service;

import com.shipitcon.domain.SlotKind;
import com.shipitcon.domain.SpeakerStatus;
import com.shipitcon.entity.ScheduleSlot;
import com.shipitcon.entity.Speaker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleCheckTest {

    private static final LocalDate DAY = LocalDate.of(2027, 9, 3);
    private long ids = 1;

    private ScheduleSlot slot(String from, String to, String room) {
        return slot(DAY, from, to, room, null, SlotKind.TALK);
    }

    private ScheduleSlot slot(LocalDate day, String from, String to, String room, Speaker speaker, SlotKind kind) {
        ScheduleSlot s = new ScheduleSlot();
        s.setId(ids++);
        s.setDate(day);
        s.setStartsAt(LocalTime.parse(from));
        s.setEndsAt(LocalTime.parse(to));
        s.setTitle("Slot " + s.getId());
        s.setRoom(room);
        s.setSpeaker(speaker);
        s.setKind(kind);
        return s;
    }

    private static Speaker speaker(long id, SpeakerStatus status) {
        Speaker s = new Speaker();
        s.setId(id);
        s.setName("Speaker " + id);
        s.setStatus(status);
        return s;
    }

    @Test
    void slotsThatOnlyTouchDontClash() {
        assertThat(ScheduleCheck.check(List.of(slot("09:00", "10:00", null), slot("10:00", "11:00", null)))).isEmpty();
    }

    @Test
    void overlappingSlotsInOneRoomClashOnce() {
        ScheduleSlot first = slot("09:00", "10:00", "Room 1");
        ScheduleSlot second = slot("09:59", "10:30", "Room 1");

        List<ScheduleCheck.Problem> problems = ScheduleCheck.check(List.of(second, first));

        assertThat(problems).singleElement().satisfies(p -> {
            assertThat(p.slotId()).isEqualTo(second.getId());
            assertThat(p.message()).contains(first.getTitle()).contains("Room 1");
        });
    }

    @Test
    void aSlotInsideAnotherClashes() {
        assertThat(ScheduleCheck.check(List.of(slot("09:00", "12:00", null), slot("10:00", "10:30", null)))).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "Main stage", "main STAGE "})
    void aBlankRoomIsTheMainStage(String room) {
        assertThat(ScheduleCheck.check(List.of(slot("09:00", "10:00", null), slot("09:30", "10:30", room)))).hasSize(1);
    }

    @Test
    void differentRoomsAtTheSameTimeAreFine() {
        assertThat(ScheduleCheck.check(List.of(slot("09:00", "10:00", "Room 1"), slot("09:00", "10:00", "Room 2")))).isEmpty();
    }

    @Test
    void theSameTimesOnDifferentDaysAreFine() {
        ScheduleSlot friday = slot(DAY, "09:00", "10:00", null, null, SlotKind.TALK);
        ScheduleSlot saturday = slot(DAY.plusDays(1), "09:00", "10:00", null, null, SlotKind.TALK);

        assertThat(ScheduleCheck.check(List.of(friday, saturday))).isEmpty();
    }

    @Test
    void aSpeakerCantBeInTwoRoomsAtOnce() {
        Speaker ada = speaker(7, SpeakerStatus.CONFIRMED);
        ScheduleSlot talk = slot(DAY, "09:00", "10:00", "Room 1", ada, SlotKind.TALK);
        ScheduleSlot panel = slot(DAY, "09:30", "10:30", "Room 2", speaker(7, SpeakerStatus.CONFIRMED), SlotKind.PANEL);

        assertThat(ScheduleCheck.check(List.of(talk, panel))).singleElement()
                .satisfies(p -> assertThat(p.message()).contains("Speaker 7 is also in"));
    }

    @Test
    void aClashInOneRoomWithTheSameSpeakerIsReportedBothWays() {
        Speaker ada = speaker(7, SpeakerStatus.CONFIRMED);

        assertThat(ScheduleCheck.check(List.of(
                slot(DAY, "09:00", "10:00", null, ada, SlotKind.TALK),
                slot(DAY, "09:30", "10:30", null, ada, SlotKind.TALK)))).hasSize(2);
    }

    @ParameterizedTest
    @EnumSource(value = SpeakerStatus.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
    void aTalkBySomeoneNotConfirmedIsFlagged(SpeakerStatus status) {
        List<ScheduleCheck.Problem> problems = ScheduleCheck.check(List.of(
                slot(DAY, "09:00", "10:00", null, speaker(1, status), SlotKind.TALK)));

        assertThat(problems).singleElement().satisfies(p -> assertThat(p.message()).isEqualTo("Speaker 1 isn't confirmed yet."));
    }

    @Test
    void aBreakHostedByAnUnconfirmedSpeakerIsntFlagged() {
        assertThat(ScheduleCheck.check(List.of(
                slot(DAY, "12:00", "13:00", null, speaker(1, SpeakerStatus.INVITED), SlotKind.BREAK)))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"10:00", "09:00"})
    void aSlotThatEndsBeforeOrAsItStartsIsFlaggedAndClashesWithNothing(String ends) {
        ScheduleSlot broken = slot("10:00", ends, null);

        List<ScheduleCheck.Problem> problems = ScheduleCheck.check(List.of(slot("08:00", "11:00", null), broken));

        assertThat(problems).singleElement().satisfies(p -> {
            assertThat(p.slotId()).isEqualTo(broken.getId());
            assertThat(p.message()).isEqualTo("Ends before it starts.");
        });
    }
}
