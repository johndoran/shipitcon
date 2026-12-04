package com.shipitcon.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** One raffle price: so many lines for so much ("3 lines for €20"). */
@Entity
@Getter
@Setter
public class RafflePrice implements EventScoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    @NotNull
    @Min(1)
    @Max(100)
    @Column(name = "line_count")
    private Integer lines = 1;

    @NotNull
    @DecimalMin("0.00")
    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Override
    public String describe() {
        return "the raffle price " + lines + (lines == 1 ? " line" : " lines");
    }
}
