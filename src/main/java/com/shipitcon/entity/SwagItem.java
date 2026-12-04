package com.shipitcon.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Swag in the cupboard. Stock carries from year to year, so it belongs to no one edition. */
@Entity
@Getter
@Setter
public class SwagItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 200)
    private String name;

    @NotNull
    @Min(0)
    private Integer inStock = 0;

    /** Blank: never flagged as running low. */
    @Min(0)
    private Integer reorderBelow;

    @Size(max = 1000)
    private String notes;

    public boolean isLow() {
        return reorderBelow != null && inStock != null && inStock < reorderBelow;
    }
}
