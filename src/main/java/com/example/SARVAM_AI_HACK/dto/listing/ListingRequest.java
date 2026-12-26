package com.example.SARVAM_AI_HACK.dto.listing;

import com.example.SARVAM_AI_HACK.entity.ListingStatus;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ListingRequest(
        @NotNull(message = "Category is required.")
        MaterialCategory category,

        @NotBlank(message = "Material name is required.")
        @Size(max = 100, message = "Material name must be at most 100 characters.")
        String material,

        @NotNull(message = "Unit is required.")
        MaterialUnit unit,

        @NotNull(message = "Quantity is required.")
        @DecimalMin(value = "0.000", message = "Quantity cannot be negative.")
        @Digits(integer = 15, fraction = 3, message = "Quantity supports up to 3 decimal places.")
        BigDecimal quantity,

        @NotNull(message = "Price per unit is required.")
        @DecimalMin(value = "0.01", message = "Price per unit must be greater than zero.")
        @Digits(integer = 16, fraction = 2, message = "Price supports up to 2 decimal places.")
        BigDecimal pricePerUnit,

        @NotNull(message = "Quality grade is required.")
        QualityGrade quality,

        @NotBlank(message = "Description is required.")
        @Size(max = 4000, message = "Description must be at most 4000 characters.")
        String description,

        @NotBlank(message = "Location is required.")
        @Size(max = 500, message = "Location must be at most 500 characters.")
        String location,

        @DecimalMin(value = "-90.0", message = "Latitude must be at least -90.")
        @DecimalMax(value = "90.0", message = "Latitude must be at most 90.")
        @Digits(integer = 3, fraction = 6, message = "Latitude supports up to 6 decimal places.")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0", message = "Longitude must be at least -180.")
        @DecimalMax(value = "180.0", message = "Longitude must be at most 180.")
        @Digits(integer = 3, fraction = 6, message = "Longitude supports up to 6 decimal places.")
        BigDecimal longitude,

        ListingStatus status
) {
}
