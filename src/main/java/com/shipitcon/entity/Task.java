package com.shipitcon.entity;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.TaskStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import com.shipitcon.team.Organiser;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Something someone has to do before (or on) the day. The run-up is these, by due date. */
@Entity
@Getter
@Setter
public class Task implements EventScoped, Owned, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    /** Who on the Team is on it. Loaded with the row: lists show the name, outside a transaction. */
    @ManyToOne(fetch = FetchType.EAGER)
    private Organiser owner;

    @NotBlank
    @Size(max = 300)
    private String title;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Area area = Area.GENERAL;


    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dueOn;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TaskStatus status = TaskStatus.TODO;

    @Size(max = 2000)
    private String notes;

    public boolean isDone() {
        return status == TaskStatus.DONE;
    }

    /** Not done and due before today. */
    public boolean isOverdue(LocalDate today) {
        return !isDone() && dueOn != null && dueOn.isBefore(today);
    }

    @Override
    public String describe() {
        return "the task “" + title + "”";
    }
}
