package com.notes.note;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Isolates create flushes so a uniqueness race does not poison the caller's transaction. */
@Service
public class NoteCreateWriter {
    private final NoteRepository repository;
    private final NoteRequestKeyRepository keyRepository;

    public NoteCreateWriter(NoteRepository repository, NoteRequestKeyRepository keyRepository) {
        this.repository = repository;
        this.keyRepository = keyRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Note saveAndFlush(Note note) {
        keyRepository.reserve(note.getRequestKey());
        Note saved = repository.saveAndFlush(note);
        NoteRequestKey key = keyRepository.findById(note.getRequestKey()).orElseThrow();
        key.setNoteId(saved.getId());
        keyRepository.saveAndFlush(key);
        return saved;
    }
}