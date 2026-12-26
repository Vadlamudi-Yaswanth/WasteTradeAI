package com.example.SARVAM_AI_HACK.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sarvam.api")
public record SarvamProperties(
        String key,
        String baseUrl,
        int connectTimeoutMs,
        int readTimeoutMs,
        String sttModel,
        String translateModel,
        String chatModel
) {
    public SarvamProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://api.sarvam.ai";
        }
        if (connectTimeoutMs <= 0) {
            connectTimeoutMs = 5000;
        }
        if (readTimeoutMs <= 0) {
            readTimeoutMs = 45000;
        }
        if (sttModel == null || sttModel.isBlank()) {
            sttModel = "saaras:v4";
        }
        if (translateModel == null || translateModel.isBlank()) {
            translateModel = "mayura:v1";
        }
        if (chatModel == null || chatModel.isBlank()) {
            chatModel = "sarvam-105b";
        }
    }

    public boolean isConfigured() {
        return key != null && !key.isBlank() && !key.startsWith("placeholder");
    }
}
