package com.example.SARVAM_AI_HACK.dto.ai;

public record TranslateResponse(
        String originalText,
        String translatedText,
        String sourceLanguageCode,
        String targetLanguageCode
) {
}
