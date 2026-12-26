package com.example.SARVAM_AI_HACK.validation;

import com.example.SARVAM_AI_HACK.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CoordinateValidatorTest {

    @Test
    void acceptsBothNullAndValidPair() {
        assertDoesNotThrow(() -> CoordinateValidator.validatePair(null, null));
        assertDoesNotThrow(() -> CoordinateValidator.validatePair(
                new BigDecimal("18.520430"),
                new BigDecimal("73.856743")
        ));
    }

    @Test
    void rejectsSingleCoordinate() {
        assertThrows(
                BadRequestException.class,
                () -> CoordinateValidator.validatePair(new BigDecimal("18.520430"), null)
        );
        assertThrows(
                BadRequestException.class,
                () -> CoordinateValidator.validatePair(null, new BigDecimal("73.856743"))
        );
    }

    @Test
    void rejectsOutOfRangeCoordinates() {
        assertThrows(
                BadRequestException.class,
                () -> CoordinateValidator.validatePair(new BigDecimal("91.0"), new BigDecimal("73.8"))
        );
        assertThrows(
                BadRequestException.class,
                () -> CoordinateValidator.validatePair(new BigDecimal("18.5"), new BigDecimal("-181.0"))
        );
    }
}
