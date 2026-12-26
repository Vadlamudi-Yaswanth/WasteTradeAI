package com.example.SARVAM_AI_HACK.ai;

import com.example.SARVAM_AI_HACK.exception.DomainException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.Map;

@Component
@EnableConfigurationProperties(SarvamProperties.class)
@Slf4j
public class SarvamClient {

    private static final String API_KEY_HEADER = "api-subscription-key";

    private final SarvamProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public SarvamClient(SarvamProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeoutMs());
        factory.setReadTimeout(properties.readTimeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
    }

    public record SttResult(String transcript, String languageCode) {
    }

    public record TranslateResult(String translatedText, String sourceLanguageCode) {
    }

    public SttResult transcribe(byte[] audioBytes, String filename, String languageCode) {
        ensureConfigured();

        String safeName = (filename == null || filename.isBlank()) ? "recording.webm" : filename;
        ByteArrayResource fileResource = new ByteArrayResource(audioBytes) {
            @Override
            public String getFilename() {
                return safeName;
            }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);
        body.add("model", properties.sttModel());
        body.add("mode", "transcribe");
        if (languageCode != null && !languageCode.isBlank()) {
            body.add("language_code", languageCode);
        } else {
            body.add("language_code", "unknown");
        }

        String raw = execute(() -> restClient.post()
                .uri("/speech-to-text")
                .header(API_KEY_HEADER, properties.key())
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(String.class), "transcription");

        JsonNode root = parseJson(raw, "transcription");
        String transcript = root.path("transcript").asString("").trim();
        String detectedLang = root.path("language_code").asString(languageCode == null ? "unknown" : languageCode);
        return new SttResult(transcript, detectedLang);
    }

    public TranslateResult translate(String text, String sourceLanguageCode, String targetLanguageCode) {
        ensureConfigured();

        Map<String, Object> payload = Map.of(
                "input", text,
                "source_language_code", sourceLanguageCode,
                "target_language_code", targetLanguageCode,
                "model", properties.translateModel()
        );

        String raw = execute(() -> restClient.post()
                .uri("/translate")
                .header(API_KEY_HEADER, properties.key())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class), "translation");

        JsonNode root = parseJson(raw, "translation");
        String translated = root.path("translated_text").asString("").trim();
        if (translated.isEmpty()) {
            throw new DomainException(
                    HttpStatus.BAD_GATEWAY,
                    "AI_MALFORMED_RESPONSE",
                    "Translation service returned an empty result. Please try again or edit manually."
            );
        }
        String resolvedSource = root.path("source_language_code").asString(sourceLanguageCode);
        return new TranslateResult(translated, resolvedSource);
    }

    public String completeChat(String systemPrompt, String userPrompt, int maxTokens) {
        ensureConfigured();

        Map<String, Object> payload = Map.of(
                "model", properties.chatModel(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                ),
                "temperature", 0.2,
                "max_tokens", maxTokens,
                "stream", false
        );

        String raw = execute(() -> restClient.post()
                .uri("/v2/chat/completions")
                .header(API_KEY_HEADER, properties.key())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(String.class), "AI assistant");

        JsonNode root = parseJson(raw, "AI assistant");
        JsonNode choice = root.path("choices").path(0);
        String finishReason = choice.path("finish_reason").asString("");
        JsonNode contentNode = choice.path("message").path("content");
        if (contentNode.isMissingNode() || contentNode.isNull() || contentNode.asString("").isBlank()) {
            log.warn("Sarvam chat completion returned empty content (finishReason={}, completionTokens={})",
                    finishReason,
                    root.path("usage").path("completion_tokens").asInt(-1));
            if ("length".equals(finishReason)) {
                throw new DomainException(
                        HttpStatus.BAD_GATEWAY,
                        "AI_TRUNCATED_RESPONSE",
                        "AI service ran out of response space before finishing. Please try a shorter description or continue manually."
                );
            }
            throw new DomainException(
                    HttpStatus.BAD_GATEWAY,
                    "AI_MALFORMED_RESPONSE",
                    "AI service returned an unexpected response. Please continue manually."
            );
        }
        return contentNode.asString("").trim();
    }

    private void ensureConfigured() {
        if (!properties.isConfigured()) {
            throw new DomainException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_UNAVAILABLE",
                    "AI assistance is not configured right now. You can continue using the manual form."
            );
        }
    }

    private String execute(java.util.function.Supplier<String> call, String operation) {
        try {
            String response = call.get();
            if (response == null || response.isBlank()) {
                throw new DomainException(
                        HttpStatus.BAD_GATEWAY,
                        "AI_MALFORMED_RESPONSE",
                        "Empty response received from " + operation + " service. Please continue manually."
                );
            }
            return response;
        } catch (HttpStatusCodeException ex) {
            int code = ex.getStatusCode().value();
            log.warn("Sarvam {} call returned HTTP {}", operation, code);
            if (code == 429) {
                throw new DomainException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "AI_RATE_LIMITED",
                        "AI assistance is temporarily rate-limited. Please wait a moment or continue manually."
                );
            }
            if (code == 401 || code == 403) {
                throw new DomainException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "AI_UNAVAILABLE",
                        "AI assistance is unavailable due to provider configuration. Please continue manually."
                );
            }
            throw new DomainException(
                    HttpStatus.BAD_GATEWAY,
                    "AI_PROVIDER_ERROR",
                    "AI " + operation + " could not be completed right now. Please continue manually."
            );
        } catch (ResourceAccessException ex) {
            boolean timeout = hasTimeoutCause(ex);
            log.warn("Sarvam {} call failed (timeout={})", operation, timeout);
            if (timeout) {
                throw new DomainException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "AI_TIMEOUT",
                        "AI " + operation + " timed out. Please try again or continue manually."
                );
            }
            throw new DomainException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_UNAVAILABLE",
                    "AI " + operation + " service is temporarily unreachable. Please continue manually."
            );
        } catch (RestClientException ex) {
            boolean timeout = hasTimeoutCause(ex);
            log.warn("Sarvam {} call failed with RestClientException (timeout={})", operation, timeout);
            if (timeout) {
                throw new DomainException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "AI_TIMEOUT",
                        "AI " + operation + " timed out. Please try again or continue manually."
                );
            }
            throw new DomainException(
                    HttpStatus.BAD_GATEWAY,
                    "AI_PROVIDER_ERROR",
                    "AI " + operation + " could not be completed right now. Please continue manually."
            );
        }
    }

    private boolean hasTimeoutCause(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof SocketTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private JsonNode parseJson(String raw, String operation) {
        try {
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            log.warn("Failed to parse JSON from Sarvam {} response", operation);
            throw new DomainException(
                    HttpStatus.BAD_GATEWAY,
                    "AI_MALFORMED_RESPONSE",
                    "AI " + operation + " returned an unreadable response. Please continue manually."
            );
        }
    }
}
