package com.example.SARVAM_AI_HACK.dto.ai;

import java.util.List;

public record TranscriptResponse(
        String transcript,
        String languageCode,
        List<String> warnings
) {
}
