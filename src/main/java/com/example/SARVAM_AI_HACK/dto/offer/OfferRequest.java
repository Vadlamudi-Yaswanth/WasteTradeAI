package com.example.SARVAM_AI_HACK.dto.offer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record OfferRequest(
        @NotNull(message = "Listing ID is required.")
        UUID listingId,

        UUID requirementId,

        @NotNull(message = "Quantity is required.")
        @DecimalMin(value = "0.001", message = "Quantity must be greater than zero.")
        @Digits(integer = 15, fraction = 3, message = "Quantity supports up to 3 decimal places.")
        BigDecimal quantity,

        @NotNull(message = "Price per unit is required.")
        @DecimalMin(value = "0.01", message = "Price per unit must be greater than zero.")
        @Digits(integer = 16, fraction = 2, message = "Price supports up to 2 decimal places.")
        BigDecimal pricePerUnit
) {
}
