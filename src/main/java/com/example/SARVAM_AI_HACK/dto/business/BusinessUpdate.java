package com.example.SARVAM_AI_HACK.dto.business;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record BusinessUpdate(
        @NotBlank(message = "Business name is required.")
        @Size(max = 160, message = "Business name must be at most 160 characters.")
        String name,

        @NotBlank(message = "Business address is required.")
        @Size(max = 500, message = "Address must be at most 500 characters.")
        String address,

        @NotBlank(message = "City is required.")
        @Size(max = 100, message = "City must be at most 100 characters.")
        String city,

        @NotBlank(message = "State is required.")
        @Size(max = 100, message = "State must be at most 100 characters.")
        String state,

        @NotBlank(message = "Postal code is required.")
        @Size(max = 12, message = "Postal code must be at most 12 characters.")
        String postalCode,

        @DecimalMin(value = "-90.0", message = "Latitude must be at least -90.")
        @DecimalMax(value = "90.0", message = "Latitude must be at most 90.")
        @Digits(integer = 3, fraction = 6, message = "Latitude supports up to 6 decimal places.")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0", message = "Longitude must be at least -180.")
        @DecimalMax(value = "180.0", message = "Longitude must be at most 180.")
        @Digits(integer = 3, fraction = 6, message = "Longitude supports up to 6 decimal places.")
        BigDecimal longitude
) {
}
