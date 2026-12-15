package com.notes.note;

import java.sql.SQLException;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleConflict(DataIntegrityViolationException exception) {
        String message = isRequestKeyUniqueConflict(exception)
                ? "This request was already submitted. Refresh to see the note."
                : "The note could not be saved because it conflicts with existing data.";
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", message));
    }

    private boolean isRequestKeyUniqueConflict(DataIntegrityViolationException exception) {
        boolean uniqueViolation = false;
        boolean requestKeyConstraint = false;
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
                uniqueViolation = true;
            }
            String detail = cause.getMessage();
            if (detail != null && detail.toLowerCase().contains("request_key")) {
                requestKeyConstraint = true;
            }
        }
        return uniqueViolation && requestKeyConstraint;
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return ResponseEntity.status(status).body(Map.of("error", exception.getReason()));
    }
}
