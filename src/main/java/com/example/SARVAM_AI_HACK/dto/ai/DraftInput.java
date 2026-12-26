package com.example.SARVAM_AI_HACK.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DraftInput(
        @NotBlank(message = "Target type is required.")
        @Pattern(regexp = "LISTING|REQUIREMENT", message = "Target type must be LISTING or REQUIREMENT.")
        String targetType,

        @NotBlank(message = "Enter text describing the material.")
        @Size(max = 2000, message = "Draft input must be at most 2,000 characters.")
        String text
) {
}
