package com.shipitcon.entity;

import com.shipitcon.domain.DealStatus;
import com.shipitcon.domain.SupplierCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import com.shipitcon.team.Organiser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** A venue (main, speaker dinner, after party) or a supplier (AV, catering, photographer, printing…). */
@Entity
@Getter
@Setter
public class Supplier implements EventScoped, Owned, HasNotes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;

    /** Who on the Team is on it. Loaded with the row: lists show the name, outside a transaction. */
    @ManyToOne(fetch = FetchType.EAGER)
    private Organiser owner;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Enumerated(EnumType.STRING)
    private SupplierCategory category = SupplierCategory.VENUE;

    @NotNull
    @Enumerated(EnumType.STRING)
    private DealStatus status = DealStatus.SHORTLIST;

    @Size(max = 200)
    private String contactName;

    @Email
    @Size(max = 200)
    private String contactEmail;

    @Size(max = 50)
    private String contactPhone;

    /** For venues: how many people it holds. */
    @Min(0)
    private Integer capacity;

    @Min(0)
    @Column(precision = 12, scale = 2)
    private BigDecimal quote;

    @Size(max = 2000)
    private String notes;

    @Override
    public String describe() {
        return name;
    }
}
