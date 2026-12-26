package com.example.SARVAM_AI_HACK.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TranslateRequest(
        @NotBlank(message = "Text to translate is required.")
        @Size(max = 1000, message = "Translation supports up to 1,000 characters per request.")
        String text,

        @NotBlank(message = "Source language is required.")
        String sourceLanguageCode,

        @NotBlank(message = "Target language is required.")
        String targetLanguageCode
) {
}
