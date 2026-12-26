package com.example.SARVAM_AI_HACK.dto.common;

import jakarta.validation.constraints.AssertTrue;

public record ConfirmRequest(
        @AssertTrue(message = "Please confirm publication before continuing.")
        boolean confirmed
) {
}
