package com.example.SARVAM_AI_HACK.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RemovalRequest(
        @NotBlank(message = "A removal reason is required.")
        @Size(max = 500, message = "Reason must be at most 500 characters.")
        String reason
) {
}
