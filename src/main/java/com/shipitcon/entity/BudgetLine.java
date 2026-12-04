package com.shipitcon.entity;

import com.shipitcon.domain.BudgetCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One cost: what it was quoted at, what we've committed to, what we've paid. */
@Entity
@Getter
@Setter
public class BudgetLine implements EventScoped, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    @NotNull
    @Enumerated(EnumType.STRING)
    private BudgetCategory category = BudgetCategory.OTHER;

    @NotBlank
    @Size(max = 300)
    private String description;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal quoted;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal committed;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal paid;

    @Size(max = 2000)
    private String notes;

    @Override
    public String describe() {
        return "the cost “" + description + "”";
    }
}
