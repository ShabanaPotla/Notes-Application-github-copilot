package com.notes.note;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class NoteService {
    private final NoteRepository repository;

    public NoteService(NoteRepository repository) {
        this.repository = repository;
    }

    public List<Note> list() {
        return repository.findAllByOrderByUpdatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Note get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
    }

    public Note create(NoteRequest request) {
        String title = validateField(request.title(), "Title is required");
        String description = validateField(request.description(), "Description is required");
        Note note = new Note();
        note.setTitle(title);
        note.setDescription(description);
        return repository.save(note);
    }

    public Note update(Long id, NoteRequest request) {
        Note note = get(id);
        String title = validateField(request.title(), "Title is required");
        String description = validateField(request.description(), "Description is required");
        note.setTitle(title);
        note.setDescription(description);
        return repository.save(note);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found");
        }
        repository.deleteById(id);
    }

    private String validateField(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }
}
