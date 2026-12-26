package com.example.SARVAM_AI_HACK.validation;

import com.example.SARVAM_AI_HACK.exception.BadRequestException;

import java.math.BigDecimal;

public final class CoordinateValidator {

    private static final BigDecimal MIN_LAT = new BigDecimal("-90");
    private static final BigDecimal MAX_LAT = new BigDecimal("90");
    private static final BigDecimal MIN_LON = new BigDecimal("-180");
    private static final BigDecimal MAX_LON = new BigDecimal("180");

    private CoordinateValidator() {
    }

    public static void validatePair(BigDecimal latitude, BigDecimal longitude) {
        if ((latitude == null) != (longitude == null)) {
            throw new BadRequestException("Latitude and longitude must both be provided or both left blank.");
        }
        if (latitude == null) {
            return;
        }
        if (latitude.compareTo(MIN_LAT) < 0 || latitude.compareTo(MAX_LAT) > 0) {
            throw new BadRequestException("Latitude must be between -90 and 90.");
        }
        if (longitude.compareTo(MIN_LON) < 0 || longitude.compareTo(MAX_LON) > 0) {
            throw new BadRequestException("Longitude must be between -180 and 180.");
        }
    }
}
