package com.notes.note;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class NoteService {
    private final NoteRepository repository;
    private final NoteCreateWriter createWriter;
    private final NoteRequestKeyRepository keyRepository;

    public NoteService(NoteRepository repository, NoteCreateWriter createWriter, NoteRequestKeyRepository keyRepository) {
        this.repository = repository;
        this.createWriter = createWriter;
        this.keyRepository = keyRepository;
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
        String requestKey = request.requestKey() == null || request.requestKey().isBlank()
                ? null : request.requestKey().trim();
        if (requestKey == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request key is required");
        }
        Optional<Note> existing = findByCreationKey(requestKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        Note note = new Note();
        note.setTitle(title);
        note.setDescription(description);
        note.setRequestKey(requestKey);
        try {
            return createWriter.saveAndFlush(note);
        } catch (DataIntegrityViolationException exception) {
            if (isRequestKeyConflict(exception)) {
                return findByCreationKey(requestKey).orElseThrow(() -> exception);
            }
            throw exception;
        }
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
        Note note = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"));
        String requestKey = note.getRequestKey();
        if (requestKey != null) {
            // Legacy notes predate the separate key table. Record a tombstone in
            // the same transaction, before the original key disappears.
            NoteRequestKey key = keyRepository.findById(requestKey)
                    .orElseGet(() -> new NoteRequestKey(requestKey, null));
            key.setNoteId(null);
            keyRepository.saveAndFlush(key);
        }
        repository.delete(note);
    }

    private Optional<Note> findByCreationKey(String requestKey) {
        Optional<NoteRequestKey> key = keyRepository.findById(requestKey);
        if (key.isPresent()) {
            Long noteId = key.get().getNoteId();
            if (noteId == null) {
                throw unavailableNote();
            }
            return Optional.of(repository.findById(noteId).orElseThrow(this::unavailableNote));
        }
        // Existing databases contain keys on notes, but not in the new table.
        return repository.findByRequestKey(requestKey);
    }

    private ResponseStatusException unavailableNote() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Note for this request key is no longer available");
    }

    private String validateField(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private boolean isRequestKeyConflict(DataIntegrityViolationException exception) {
        boolean uniqueViolation = false;
        boolean requestKeyConstraint = false;
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
                uniqueViolation = true;
            }
            String message = cause.getMessage();
            if (message != null && message.toLowerCase().contains("request_key")) {
                requestKeyConstraint = true;
            }
        }
        return uniqueViolation && requestKeyConstraint;
    }
}
