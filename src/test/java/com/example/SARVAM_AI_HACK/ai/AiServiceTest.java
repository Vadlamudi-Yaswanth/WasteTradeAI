package com.example.SARVAM_AI_HACK.ai;

import com.example.SARVAM_AI_HACK.dto.ai.DraftInput;
import com.example.SARVAM_AI_HACK.dto.ai.DraftResponse;
import com.example.SARVAM_AI_HACK.dto.ai.ExplanationResponse;
import com.example.SARVAM_AI_HACK.dto.ai.MatchExplanationRequest;
import com.example.SARVAM_AI_HACK.dto.ai.TranscriptResponse;
import com.example.SARVAM_AI_HACK.dto.ai.TranslateRequest;
import com.example.SARVAM_AI_HACK.dto.ai.TranslateResponse;
import com.example.SARVAM_AI_HACK.dto.common.PageResponse;
import com.example.SARVAM_AI_HACK.dto.marketplace.ListingSummary;
import com.example.SARVAM_AI_HACK.dto.match.MatchResponse;
import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;
import com.example.SARVAM_AI_HACK.entity.UserRole;
import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import com.example.SARVAM_AI_HACK.exception.DomainException;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import com.example.SARVAM_AI_HACK.service.MatchingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiServiceTest {

    private SarvamClient sarvamClient;
    private MatchingService matchingService;
    private AiService aiService;

    @BeforeEach
    void setUp() {
        sarvamClient = mock(SarvamClient.class);
        matchingService = mock(MatchingService.class);
        aiService = new AiService(sarvamClient, matchingService, new ObjectMapper());
    }

    @Test
    void transcribeValidatesAudioAndReturnsTranscriptWithEmptyWarning() {
        MockMultipartFile empty = new MockMultipartFile("audio", "e.webm", "audio/webm", new byte[0]);
        assertThrows(BadRequestException.class, () -> aiService.transcribe(empty, "hi-IN"));

        MockMultipartFile badType = new MockMultipartFile("audio", "a.pdf", "application/pdf", new byte[]{1, 2, 3});
        assertThrows(BadRequestException.class, () -> aiService.transcribe(badType, "hi-IN"));

        byte[] oversized = new byte[(int) AiService.MAX_AUDIO_BYTES + 1];
        MockMultipartFile big = new MockMultipartFile("audio", "big.wav", "audio/wav", oversized);
        assertThrows(BadRequestException.class, () -> aiService.transcribe(big, "hi-IN"));

        MockMultipartFile valid = new MockMultipartFile("audio", "clip.webm", "audio/webm", new byte[]{1, 2, 3});
        when(sarvamClient.transcribe(any(), anyString(), anyString()))
                .thenReturn(new SarvamClient.SttResult("", "hi-IN"));
        TranscriptResponse emptySpeech = aiService.transcribe(valid, "hi-IN");
        assertEquals("", emptySpeech.transcript());
        assertFalse(emptySpeech.warnings().isEmpty());

        when(sarvamClient.transcribe(any(), anyString(), anyString()))
                .thenReturn(new SarvamClient.SttResult("500 kg aluminium scrap in Pune", "en-IN"));
        TranscriptResponse ok = aiService.transcribe(valid, "en-IN");
        assertEquals("500 kg aluminium scrap in Pune", ok.transcript());
        assertTrue(ok.warnings().isEmpty());
    }

    @Test
    void translateRejectsUnsupportedAndSameLanguagePairs() {
        assertThrows(BadRequestException.class, () -> aiService.translate(new TranslateRequest("hello", "fr-FR", "en-IN")));
        assertThrows(BadRequestException.class, () -> aiService.translate(new TranslateRequest("hello", "en-IN", "en-IN")));

        when(sarvamClient.translate("नमस्ते", "hi-IN", "en-IN"))
                .thenReturn(new SarvamClient.TranslateResult("Hello", "hi-IN"));

        TranslateResponse res = aiService.translate(new TranslateRequest("नमस्ते", "hi-IN", "en-IN"));
        assertEquals("Hello", res.translatedText());
        assertEquals("en-IN", res.targetLanguageCode());
    }

    @Test
    void extractDraftValidatesJsonAndIgnoresInvalidValues() {
        String validJson = """
                ```json
                {
                  "category": "METAL",
                  "material": "Aluminium Scrap",
                  "unit": "KG",
                  "quantity": "1200",
                  "pricePerUnit": "185.50",
                  "quality": "A",
                  "location": "Pune",
                  "description": "Clean industrial scrap"
                }
                ```
                """;
        when(sarvamClient.completeChat(anyString(), anyString(), anyInt())).thenReturn(validJson);
        DraftResponse draft = aiService.extractDraft(new DraftInput("LISTING", "1200 kg aluminium scrap"));
        assertEquals(MaterialCategory.METAL, draft.category());
        assertEquals(MaterialUnit.KG, draft.unit());
        assertEquals(QualityGrade.A, draft.quality());
        assertEquals("1200", draft.quantity());
        assertEquals("185.5", draft.pricePerUnit());
        assertTrue(draft.warnings().isEmpty());

        String invalidJson = """
                {
                  "category": "GLASS",
                  "unit": "LITRE",
                  "quantity": "-10",
                  "minPrice": "200",
                  "maxPrice": "100",
                  "quality": "Z"
                }
                """;
        when(sarvamClient.completeChat(anyString(), anyString(), anyInt())).thenReturn(invalidJson);
        DraftResponse sanitized = aiService.extractDraft(new DraftInput("REQUIREMENT", "bad output"));
        assertNull(sanitized.category());
        assertNull(sanitized.unit());
        assertNull(sanitized.quantity());
        assertNull(sanitized.minPrice());
        assertNull(sanitized.maxPrice());
        assertNull(sanitized.quality());
        assertFalse(sanitized.warnings().isEmpty());

        when(sarvamClient.completeChat(anyString(), anyString(), anyInt())).thenReturn("not json at all");
        DraftResponse malformed = aiService.extractDraft(new DraftInput("LISTING", "hello"));
        assertTrue(malformed.suggestedFields().isEmpty());
        assertFalse(malformed.warnings().isEmpty());
    }

    @Test
    void explainMatchUsesServerComputedMatchFactorsAndHandlesNotFound() {
        UUID reqId = UUID.randomUUID();
        UUID listingId = UUID.randomUUID();
        AuthenticatedUser principal = new AuthenticatedUser(UUID.randomUUID(), UUID.randomUUID(), "b@co.in", UserRole.USER);

        ListingSummary summary = new ListingSummary(
                listingId, UUID.randomUUID(), "EcoMetals", MaterialCategory.METAL,
                "Aluminium Scrap", MaterialUnit.KG, "800.000", "180.00", QualityGrade.A,
                "Pune", false, null, Instant.now(), Instant.now()
        );
        MatchResponse match = new MatchResponse(
                summary, 95, null, false,
                List.of(new MatchResponse.ScoreFactor("distance", "Distance", 0, 5, false, "Distance unknown"))
        );
        when(matchingService.findMatches(reqId, principal, 0, MatchingService.MAX_PAGE_SIZE))
                .thenReturn(new PageResponse<>(List.of(match), 0, 50, 1));
        when(sarvamClient.completeChat(anyString(), anyString(), anyInt()))
                .thenReturn("This listing scores 95/100 because material, quantity, quality, and price align. Distance is unknown.");

        ExplanationResponse res = aiService.explainMatch(new MatchExplanationRequest(reqId, listingId), principal);
        assertEquals(95, res.score());
        assertTrue(res.explanation().contains("95/100"));

        assertThrows(ResourceNotFoundException.class,
                () -> aiService.explainMatch(new MatchExplanationRequest(reqId, UUID.randomUUID()), principal));
    }

    @Test
    void unconfiguredSarvamClientThrowsServiceUnavailable() {
        SarvamClient client = new SarvamClient(
                new SarvamProperties("placeholder-not-used-yet", "https://api.sarvam.ai", 2000, 2000, null, null, null),
                new ObjectMapper()
        );
        DomainException ex = assertThrows(
                DomainException.class,
                () -> client.translate("hi", "en-IN", "hi-IN")
        );
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertEquals("AI_UNAVAILABLE", ex.getCode());
    }

    @Test
    void draftAndExplainUseReasoningSafeTokenBudgets() {
        assertTrue(AiService.DRAFT_MAX_TOKENS >= 4096);
        assertTrue(AiService.EXPLAIN_MAX_TOKENS >= 2048);

        String requirementJson = """
                {"category":"METAL","material":"aluminium","unit":"KG","quantity":"120","pricePerUnit":null,"minPrice":null,"maxPrice":"100","quality":"A","location":"Mumbai","description":"Aluminium A grade 120 kg at 100 rupees per kg in Mumbai"}
                """;
        when(sarvamClient.completeChat(anyString(), anyString(), org.mockito.ArgumentMatchers.eq(AiService.DRAFT_MAX_TOKENS)))
                .thenReturn(requirementJson);

        DraftResponse draft = aiService.extractDraft(
                new DraftInput("REQUIREMENT", "i have aluminium A grade 120 kg each kg is for 100 rupees at Mumbai")
        );
        assertEquals(MaterialCategory.METAL, draft.category());
        assertEquals("aluminium", draft.material());
        assertEquals(MaterialUnit.KG, draft.unit());
        assertEquals("120", draft.quantity());
        assertNull(draft.pricePerUnit());
        assertNull(draft.minPrice());
        assertEquals("100", draft.maxPrice());
        assertEquals(QualityGrade.A, draft.quality());
        assertEquals("Mumbai", draft.location());
    }
}
