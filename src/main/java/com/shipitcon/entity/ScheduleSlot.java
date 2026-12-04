package com.shipitcon.entity;

import com.shipitcon.domain.SlotKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/** One slot on the schedule: a talk, a break, doors opening. */
@Entity
@Getter
@Setter
public class ScheduleSlot implements EventScoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    @NotNull
    @Column(name = "slot_date")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotNull
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startsAt;

    @NotNull
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endsAt;

    @NotBlank
    @Size(max = 300)
    private String title;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SlotKind kind = SlotKind.TALK;

    /** Blank means the main stage. */
    @Size(max = 100)
    private String room;

    @ManyToOne(fetch = FetchType.EAGER)
    private Speaker speaker;

    @Override
    public String describe() {
        return "the slot “" + title + "”";
    }
}
