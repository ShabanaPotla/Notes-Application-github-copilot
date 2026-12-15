package com.notes.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Durable record of a creation key, retained even after its note is deleted. */
@Entity
@Table(name = "note_request_keys")
public class NoteRequestKey {
    @Id
    @Column(name = "request_key", length = 64)
    private String requestKey;

    @Column(name = "note_id")
    private Long noteId;

    protected NoteRequestKey() {
    }

    public NoteRequestKey(String requestKey, Long noteId) {
        this.requestKey = requestKey;
        this.noteId = noteId;
    }

    public String getRequestKey() {
        return requestKey;
    }

    public Long getNoteId() {
        return noteId;
    }

    public void setNoteId(Long noteId) {
        this.noteId = noteId;
    }
}