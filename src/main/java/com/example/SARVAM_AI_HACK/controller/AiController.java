package com.example.SARVAM_AI_HACK.controller;

import com.example.SARVAM_AI_HACK.ai.AiService;
import com.example.SARVAM_AI_HACK.dto.ai.DraftInput;
import com.example.SARVAM_AI_HACK.dto.ai.DraftResponse;
import com.example.SARVAM_AI_HACK.dto.ai.ExplanationResponse;
import com.example.SARVAM_AI_HACK.dto.ai.MatchExplanationRequest;
import com.example.SARVAM_AI_HACK.dto.ai.TranscriptResponse;
import com.example.SARVAM_AI_HACK.dto.ai.TranslateRequest;
import com.example.SARVAM_AI_HACK.dto.ai.TranslateResponse;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping(value = "/transcribe", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TranscriptResponse> transcribe(
            @RequestPart("audio") MultipartFile audio,
            @RequestParam(required = false) String languageCode
    ) {
        return ResponseEntity.ok(aiService.transcribe(audio, languageCode));
    }

    @PostMapping("/translate")
    public ResponseEntity<TranslateResponse> translate(
            @Valid @RequestBody TranslateRequest request
    ) {
        return ResponseEntity.ok(aiService.translate(request));
    }

    @PostMapping("/draft")
    public ResponseEntity<DraftResponse> draft(
            @Valid @RequestBody DraftInput input
    ) {
        return ResponseEntity.ok(aiService.extractDraft(input));
    }

    @PostMapping("/explain")
    public ResponseEntity<ExplanationResponse> explain(
            @Valid @RequestBody MatchExplanationRequest request,
            @AuthenticationPrincipal AuthenticatedUser principal
    ) {
        return ResponseEntity.ok(aiService.explainMatch(request, principal));
    }
}
