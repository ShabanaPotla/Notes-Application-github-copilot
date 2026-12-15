package com.notes;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.notes.note.ApiExceptionHandler;
import com.notes.note.NoteRequest;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class ApiAndRequestValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void blankTitleMessageNamesTheField() {
        Set<ConstraintViolation<NoteRequest>> violations = validator.validate(new NoteRequest(" ", "Description"));

        assertEquals(1, violations.size());
        assertEquals("Title is required", violations.iterator().next().getMessage());
    }

    @Test
    void blankDescriptionMessageNamesTheField() {
        Set<ConstraintViolation<NoteRequest>> violations = validator.validate(new NoteRequest("Title", ""));

        assertEquals(1, violations.size());
        assertEquals("Description is required", violations.iterator().next().getMessage());
    }

    @Test
    void validRequestHasNoViolations() {
        assertTrue(validator.validate(new NoteRequest("Title", "Description", "key")).isEmpty());
    }

    @Test
    void titleAndDescriptionMaximumLengthsAreAccepted() {
        assertTrue(validator.validate(new NoteRequest("T".repeat(200), "D".repeat(10000))).isEmpty());
    }

    @Test
    void titleAndDescriptionOverMaximumLengthsAreRejected() {
        assertEquals(2, validator.validate(new NoteRequest("T".repeat(201), "D".repeat(10001))).size());
    }

    @Test
    void requestKeyMentionWithoutUniqueViolationUsesNeutralMessage() {
        ResponseEntity<Map<String, String>> response = handler.handleConflict(
                new DataIntegrityViolationException("x", new RuntimeException("Unique index violation: REQUEST_KEY")));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(errorMessage(response).contains("conflicts with existing data"));
    }

    @Test
    void otherIntegrityErrorUsesNeutralMessage() {
        ResponseEntity<Map<String, String>> response = handler.handleConflict(
                new DataIntegrityViolationException("x", new java.sql.SQLException("Unique index on TITLE", "23505")));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(errorMessage(response).contains("conflicts with existing data"));
    }

    @Test
    void requestKeyUniqueConflictHasRetryMessage() {
        ResponseEntity<Map<String, String>> response = handler.handleConflict(
                new DataIntegrityViolationException("x", new java.sql.SQLException("Unique index on REQUEST_KEY", "23505")));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(errorMessage(response).contains("already submitted"));
    }

    private String errorMessage(ResponseEntity<Map<String, String>> response) {
        Map<String, String> body = response.getBody();
        if (body == null) {
            return "";
        }
        return body.getOrDefault("error", "");
    }
}
