package com.example.SARVAM_AI_HACK;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SarvamAiHackApplicationTests {
    @Test
    void homeReturnsRunningMessage() {
        assertEquals("Application is running", new HomeController().home());
    }
}
