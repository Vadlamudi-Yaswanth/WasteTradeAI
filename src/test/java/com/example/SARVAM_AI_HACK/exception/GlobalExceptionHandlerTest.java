package com.example.SARVAM_AI_HACK.exception;

import com.example.SARVAM_AI_HACK.dto.common.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleDomainExceptionReturnsStructuredErrorResponse() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/listings/123");

        ResponseEntity<ErrorResponse> response = handler.handleDomain(
                new ResourceNotFoundException("Listing not found"),
                request
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().status());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("Listing not found", response.getBody().message());
        assertEquals("/api/v1/listings/123", response.getBody().path());
        assertNotNull(response.getBody().timestamp());
        assertNull(response.getBody().fieldErrors());
    }

    @Test
    void handleConflictExceptionReturns409() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/offers/1/accept");

        ResponseEntity<ErrorResponse> response = handler.handleDomain(
                new ConflictException("Insufficient available quantity"),
                request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CONFLICT", response.getBody().code());
    }

    @Test
    void handleUnexpectedHidesInternalDetails() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/test");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(
                new RuntimeException("sensitive internal sql detail"),
                request
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertEquals("An unexpected error occurred.", response.getBody().message());
    }
}
