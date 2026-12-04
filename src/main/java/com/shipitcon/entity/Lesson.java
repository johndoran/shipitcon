package com.shipitcon.entity;

import com.shipitcon.domain.Area;
import com.shipitcon.domain.LessonStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Something learned one year to do differently the next. Carries across editions. */
@Entity
@Getter
@Setter
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Area area = Area.GENERAL;

    @NotBlank
    @Size(max = 1000)
    @Column(name = "lesson")
    private String text;

    /** The edition it came from, e.g. "2022". */
    @Size(max = 20)
    private String learnedIn;

    @NotNull
    @Enumerated(EnumType.STRING)
    private LessonStatus status = LessonStatus.OPEN;
}
