package com.notes;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.notes.note.Note;
import com.notes.note.NoteRepository;
import com.notes.note.NoteRequest;
import com.notes.note.NoteService;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {
    @Mock
    private NoteRepository repository;

    @InjectMocks
    private NoteService service;

    @Test
    void createSavesTrimmedNote() {
        Note saved = new Note();
        saved.setTitle("Title");
        saved.setDescription("Description");
        when(repository.save(any(Note.class))).thenReturn(saved);

        Note result = service.create(new NoteRequest(" Title ", " Description "));

        assertEquals("Title", result.getTitle());
        assertEquals("Description", result.getDescription());
    }

    @Test
    void createRejectsWhitespace() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.create(new NoteRequest("  ", "Description")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(repository, never()).save(any(Note.class));
    }

    @Test
    void createRejectsWhitespaceDescription() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.create(new NoteRequest("Title", " \t ")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(repository, never()).save(any(Note.class));
    }

    @Test
    void repeatedRequestKeyReturnsExistingNoteWithoutSaving() {
        Note existing = new Note();
        existing.setTitle("Title");
        when(repository.findByRequestKey("key-1")).thenReturn(Optional.of(existing));

        Note result = service.create(new NoteRequest("Title", "Description", "key-1"));

        assertSame(existing, result);
        verify(repository, never()).save(any(Note.class));
    }

    @Test
    void newRequestKeyIsStoredWithNote() {
        when(repository.findByRequestKey("key-2")).thenReturn(Optional.empty());
        when(repository.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Note result = service.create(new NoteRequest("Title", "Description", " key-2 "));

        assertEquals("key-2", result.getRequestKey());
    }

    @Test
    void identicalContentWithDifferentKeysCreatesSeparateNotes() {
        when(repository.findByRequestKey(any())).thenReturn(Optional.empty());
        when(repository.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Note first = service.create(new NoteRequest("Same", "Same", "key-a"));
        Note second = service.create(new NoteRequest("Same", "Same", "key-b"));

        assertNotSame(first, second);
        verify(repository, times(2)).save(any(Note.class));
    }

    @Test
    void blankRequestKeyIsTreatedAsNoKey() {
        when(repository.save(any(Note.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Note result = service.create(new NoteRequest("Title", "Description", "   "));

        assertNull(result.getRequestKey());
        verify(repository, never()).findByRequestKey(any());
    }

    @Test
    void invalidCreateWithKeyDoesNotSave() {
        assertThrows(ResponseStatusException.class,
                () -> service.create(new NoteRequest(" ", "Description", "key-3")));

        verify(repository, never()).save(any(Note.class));
    }

    @Test
    void listReturnsNotesFromRepositoryInUpdatedOrder() {
        List<Note> notes = List.of(new Note(), new Note());
        when(repository.findAllByOrderByUpdatedAtDesc()).thenReturn(notes);

        List<Note> result = service.list();

        assertSame(notes, result);
        verify(repository).findAllByOrderByUpdatedAtDesc();
    }

    @Test
    void updateChangesExistingValidNote() {
        Note existing = new Note();
        existing.setTitle("Old");
        existing.setDescription("Old description");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        Note result = service.update(1L, new NoteRequest(" New ", " New description "));

        assertEquals("New", result.getTitle());
        assertEquals("New description", result.getDescription());
    }

    @Test
    void invalidUpdateDoesNotSave() {
        Note existing = new Note();
        existing.setTitle("Old");
        existing.setDescription("Old description");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.update(1L, new NoteRequest("Title", "  ")));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(repository, never()).save(any(Note.class));
        assertEquals("Old", existing.getTitle());
        assertEquals("Old description", existing.getDescription());
    }

    @Test
    void getExistingNoteReturnsRepositoryNote() {
        Note existing = new Note();
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        assertSame(existing, service.get(1L));
    }

    @Test
    void missingNoteUpdateReturnsNotFoundBeforeValidation() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.update(99L, new NoteRequest("  ", "  ")));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(repository, never()).save(any(Note.class));
    }

    @Test
    void getMissingNoteThrowsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.get(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void deleteMissingNoteThrowsNotFound() {
        when(repository.existsById(99L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.delete(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(repository, never()).deleteById(99L);
    }

    @Test
    void deleteExistingNote() {
        when(repository.existsById(1L)).thenReturn(true);

        service.delete(1L);

        verify(repository).deleteById(1L);
    }
}
