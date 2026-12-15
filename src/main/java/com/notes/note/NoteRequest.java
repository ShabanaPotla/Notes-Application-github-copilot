package com.notes.note;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank(message = "Title is required") @Size(max = 200, message = "Title must be at most 200 characters") String title,
        @NotBlank(message = "Description is required") @Size(max = 10000, message = "Description must be at most 10000 characters") String description,
        @Size(max = 64, message = "Request key must be at most 64 characters") String requestKey
) {
    public NoteRequest(String title, String description) {
        this(title, description, null);
    }
}
