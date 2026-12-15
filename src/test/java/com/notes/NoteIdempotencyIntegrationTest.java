package com.notes;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.notes.note.Note;
import com.notes.note.NoteCreateWriter;
import com.notes.note.NoteRepository;
import com.notes.note.NoteRequest;
import com.notes.note.NoteRequestKeyRepository;
import com.notes.note.NoteService;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:note_idempotency;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class NoteIdempotencyIntegrationTest {
    @Autowired private NoteService service;
    @Autowired private NoteRepository notes;
    @Autowired private NoteRequestKeyRepository keys;
    @Autowired private NoteCreateWriter writer;
    @Autowired private MockMvc mvc;
    @Autowired private PlatformTransactionManager transactionManager;

    private String key() {
        return UUID.randomUUID().toString();
    }

    private NoteRequest request(String key) {
        return new NoteRequest("Original", "Description", key);
    }

    @Test
    void editRetryReturnsCurrentStateAndDeleteRetryReturns404() throws Exception {
        String key = key();
        Note created = service.create(request(key));
        service.update(created.getId(), new NoteRequest("Edited", "Edited description"));

        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Original\",\"description\":\"Description\",\"requestKey\":\"" + key + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(created.getId()))
                .andExpect(jsonPath("$.title").value("Edited"));

        service.delete(created.getId());
        assertFalse(notes.findById(created.getId()).isPresent());
        assertTrue(keys.findById(key).isPresent());
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Original\",\"description\":\"Description\",\"requestKey\":\"" + key + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Note for this request key is no longer available"));
        assertTrue(notes.findByRequestKey(key).isEmpty());
    }

    @Test
    void distinctKeysPermitIdenticalContent() {
        Note first = service.create(request(key()));
        Note second = service.create(request(key()));
        assertNotEquals(first.getId(), second.getId());
        assertTrue(notes.findById(first.getId()).isPresent());
        assertTrue(notes.findById(second.getId()).isPresent());
    }

    @Test
    void legacyKeysAndUnkeyedNotesRemainCompatible() {
        String key = key();
        Note legacy = new Note();
        legacy.setTitle("Legacy");
        legacy.setDescription("Existing data");
        legacy.setRequestKey(key);
        legacy = notes.saveAndFlush(legacy);
        Note unkeyed = new Note();
        unkeyed.setTitle("Unkeyed");
        unkeyed.setDescription("Existing data");
        unkeyed = notes.saveAndFlush(unkeyed);

        assertTrue(keys.findById(key).isEmpty());
        assertEquals(legacy.getId(), service.create(request(key)).getId());
        service.delete(legacy.getId());
        assertFalse(notes.findById(legacy.getId()).isPresent());
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.create(request(key)))
                .getStatusCode().value());
        assertTrue(notes.findById(unkeyed.getId()).isPresent());
    }

    @Test
    void failedInsertRollsBackReservation() {
        String key = key();
        Note invalid = new Note();
        invalid.setRequestKey(key);
        ConstraintViolationException failure = assertThrows(ConstraintViolationException.class,
            () -> writer.saveAndFlush(invalid));
        assertFalse(failure.getConstraintViolations().isEmpty());
        assertTrue(keys.findById(key).isEmpty());
        assertTrue(notes.findByRequestKey(key).isEmpty());
        assertTrue(service.create(request(key)).getId() != null);
    }

    @Test
    void legacyNoteUniqueConflictRollsBackReservedKey() {
        String key = key();
        Note legacy = new Note();
        legacy.setTitle("Legacy");
        legacy.setDescription("Existing data");
        legacy.setRequestKey(key);
        Long id = notes.saveAndFlush(legacy).getId();
        Note duplicate = new Note();
        duplicate.setTitle("Duplicate");
        duplicate.setDescription("Existing key");
        duplicate.setRequestKey(key);

        DataIntegrityViolationException failure = assertThrows(DataIntegrityViolationException.class,
                () -> writer.saveAndFlush(duplicate));
        assertTrue(failure.getMostSpecificCause().getMessage().toLowerCase().contains("request_key"));
        assertTrue(keys.findById(key).isEmpty());
        assertEquals(id, service.create(request(key)).getId());
    }

    @Test
    void simultaneousCreatesShareOneNote() throws Exception {
        String key = key();
        int count = 8;
        ExecutorService pool = Executors.newFixedThreadPool(count);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Long>> results = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                results.add(pool.submit(() -> {
                    await(start);
                    return service.create(request(key)).getId();
                }));
            }
            start.countDown();
            Long id = results.get(0).get(30, TimeUnit.SECONDS);
            for (Future<Long> result : results) {
                assertEquals(id, result.get(30, TimeUnit.SECONDS));
            }
            assertEquals(id, notes.findByRequestKey(key).orElseThrow().getId());
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void simultaneousRetryAndDeleteNeverRecreate() throws Exception {
        String key = key();
        Long id = service.create(request(key)).getId();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<?> deletion = pool.submit(() -> {
                await(start);
                service.delete(id);
                return null;
            });
            Future<?> retry = pool.submit(() -> {
                await(start);
                try {
                    assertEquals(id, service.create(request(key)).getId());
                } catch (ResponseStatusException exception) {
                    assertEquals(404, exception.getStatusCode().value());
                }
                return null;
            });
            start.countDown();
            deletion.get(30, TimeUnit.SECONDS);
            retry.get(30, TimeUnit.SECONDS);
            assertEquals(404, assertThrows(ResponseStatusException.class, () -> service.create(request(key)))
                    .getStatusCode().value());
            assertTrue(notes.findByRequestKey(key).isEmpty());
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void bothCreatesPassLookupBeforeEitherReservesKey() throws Exception {
        String key = key();
        CountDownLatch reachedWriter = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch winnerCommitted = new CountDownLatch(1);
        AtomicInteger writerCalls = new AtomicInteger();
        NoteCreateWriter controlledWriter = mock(NoteCreateWriter.class, delegatesTo(writer));
        doAnswer(invocation -> {
            int order = writerCalls.getAndIncrement();
            reachedWriter.countDown();
            await(release);
            if (order == 0) {
                try {
                    return writer.saveAndFlush(invocation.getArgument(0));
                } finally {
                    winnerCommitted.countDown();
                }
            }
            await(winnerCommitted);
            return writer.saveAndFlush(invocation.getArgument(0));
        }).when(controlledWriter).saveAndFlush(any(Note.class));
        NoteService controlled = new NoteService(notes, controlledWriter, keys);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Note> first = pool.submit(() -> inTransaction(() -> controlled.create(request(key))));
            Future<Note> second = pool.submit(() -> inTransaction(() -> controlled.create(request(key))));
            assertTrue(reachedWriter.await(10, TimeUnit.SECONDS), "both creates must observe an absent key");
            release.countDown();
            Long id = first.get(20, TimeUnit.SECONDS).getId();
            assertEquals(id, second.get(20, TimeUnit.SECONDS).getId());
            assertEquals(2, writerCalls.get());
            assertEquals(id, keys.findById(key).orElseThrow().getNoteId());
            assertEquals(id, notes.findByRequestKey(key).orElseThrow().getId());
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void simultaneousLegacyReplaysBothFindOriginalWithoutReservation() throws Exception {
        String key = key();
        Note legacy = new Note();
        legacy.setTitle("Legacy");
        legacy.setDescription("Existing data");
        legacy.setRequestKey(key);
        Long id = notes.saveAndFlush(legacy).getId();
        CountDownLatch beforeLookup = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        NoteRepository controlledNotes = mock(NoteRepository.class, delegatesTo(notes));
        doAnswer(invocation -> {
            beforeLookup.countDown();
            await(release);
            return notes.findByRequestKey(key);
        }).when(controlledNotes).findByRequestKey(eq(key));
        NoteService controlled = new NoteService(controlledNotes, writer, keys);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Long> first = pool.submit(() -> inTransaction(() -> controlled.create(request(key))).getId());
            Future<Long> second = pool.submit(() -> inTransaction(() -> controlled.create(request(key))).getId());
            assertTrue(beforeLookup.await(10, TimeUnit.SECONDS), "both retries must observe no key row");
            release.countDown();
            assertEquals(id, first.get(20, TimeUnit.SECONDS));
            assertEquals(id, second.get(20, TimeUnit.SECONDS));
            assertTrue(keys.findById(key).isEmpty());
            assertEquals(id, notes.findByRequestKey(key).orElseThrow().getId());
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void staleCreateCannotRecreateAfterWinnerIsDeleted() throws Exception {
        String key = key();
        CountDownLatch beforeReservation = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        NoteCreateWriter controlledWriter = mock(NoteCreateWriter.class, delegatesTo(writer));
        doAnswer(invocation -> {
            beforeReservation.countDown();
            await(release);
            return writer.saveAndFlush(invocation.getArgument(0));
        }).when(controlledWriter).saveAndFlush(any(Note.class));
        NoteService controlled = new NoteService(notes, controlledWriter, keys);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> retry = pool.submit(() -> retryStatus(controlled, key));
            assertTrue(beforeReservation.await(10, TimeUnit.SECONDS), "stale create must finish its lookup first");
            Long id = service.create(request(key)).getId();
            service.delete(id);
            release.countDown();
            assertEquals(404, retry.get(20, TimeUnit.SECONDS));
            assertNull(keys.findById(key).orElseThrow().getNoteId());
            assertTrue(notes.findByRequestKey(key).isEmpty());
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void retainedKeyRetryReadsDeletedNoteAfterDeleteCommits() throws Exception {
        String key = key();
        Long id = service.create(request(key)).getId();
        CountDownLatch keyRead = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        NoteRequestKeyRepository controlledKeys = mock(NoteRequestKeyRepository.class, delegatesTo(keys));
        doAnswer(invocation -> {
            var found = keys.findById(key);
            assertTrue(found.isPresent());
            keyRead.countDown();
            await(release);
            return found;
        }).when(controlledKeys).findById(eq(key));
        NoteService controlled = new NoteService(notes, writer, controlledKeys);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> retry = pool.submit(() -> retryStatus(controlled, key));
            assertTrue(keyRead.await(10, TimeUnit.SECONDS), "retry must read the live key first");
            service.delete(id);
            release.countDown();
            assertEquals(404, retry.get(20, TimeUnit.SECONDS));
            assertTrue(keys.findById(key).isPresent());
            assertNull(keys.findById(key).orElseThrow().getNoteId());
            assertTrue(notes.findByRequestKey(key).isEmpty());
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void legacyRetryMissingKeyBeforeDeleteCannotRecreateAfterDeleteCommits() throws Exception {
        String key = key();
        Note legacy = new Note();
        legacy.setTitle("Legacy");
        legacy.setDescription("Existing data");
        legacy.setRequestKey(key);
        Long id = notes.saveAndFlush(legacy).getId();
        CountDownLatch beforeLegacyLookup = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        NoteRepository controlledNotes = mock(NoteRepository.class, delegatesTo(notes));
        doAnswer(invocation -> {
            beforeLegacyLookup.countDown();
            await(release);
            return notes.findByRequestKey(key);
        }).when(controlledNotes).findByRequestKey(eq(key));
        NoteService controlled = new NoteService(controlledNotes, writer, keys);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> retry = pool.submit(() -> retryStatus(controlled, key));
            assertTrue(beforeLegacyLookup.await(10, TimeUnit.SECONDS), "retry must first observe no key row");
            service.delete(id);
            release.countDown();
            assertEquals(404, retry.get(20, TimeUnit.SECONDS));
            assertNull(keys.findById(key).orElseThrow().getNoteId());
            assertTrue(notes.findByRequestKey(key).isEmpty());
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void legacyRetryThatReadsNoteBeforeDeleteMayReturnThatNote() throws Exception {
        String key = key();
        Note legacy = new Note();
        legacy.setTitle("Legacy");
        legacy.setDescription("Existing data");
        legacy.setRequestKey(key);
        Long id = notes.saveAndFlush(legacy).getId();
        CountDownLatch noteRead = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        NoteRepository controlledNotes = mock(NoteRepository.class, delegatesTo(notes));
        doAnswer(invocation -> {
            var found = notes.findByRequestKey(key);
            assertTrue(found.isPresent());
            noteRead.countDown();
            await(release);
            return found;
        }).when(controlledNotes).findByRequestKey(eq(key));
        NoteService controlled = new NoteService(controlledNotes, writer, keys);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Long> retry = pool.submit(() -> inTransaction(() -> controlled.create(request(key))).getId());
            assertTrue(noteRead.await(10, TimeUnit.SECONDS), "retry must read the legacy note first");
            service.delete(id);
            release.countDown();
            assertEquals(id, retry.get(20, TimeUnit.SECONDS));
            assertEquals(404, retryStatus(service, key));
            assertNull(keys.findById(key).orElseThrow().getNoteId());
            assertTrue(notes.findByRequestKey(key).isEmpty());
        } finally {
            release.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(15, TimeUnit.SECONDS));
        }
    }

    @Test
    void rolledBackDeletesRestoreNotesAndKeyState() {
        String currentKey = key();
        Long currentId = service.create(request(currentKey)).getId();
        String legacyKey = key();
        Note legacy = new Note();
        legacy.setTitle("Legacy");
        legacy.setDescription("Existing data");
        legacy.setRequestKey(legacyKey);
        Long legacyId = notes.saveAndFlush(legacy).getId();

        for (Long id : List.of(currentId, legacyId)) {
            IllegalStateException failure = assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactionManager).execute(status -> {
                service.delete(id);
                notes.flush();
                throw new IllegalStateException("force rollback");
            }));
            assertEquals("force rollback", failure.getMessage());
        }
        assertEquals(currentId, keys.findById(currentKey).orElseThrow().getNoteId());
        assertTrue(keys.findById(legacyKey).isEmpty());
        assertEquals(currentId, service.create(request(currentKey)).getId());
        assertEquals(legacyId, service.create(request(legacyKey)).getId());
    }

    private int retryStatus(NoteService controlled, String key) {
        try {
            inTransaction(() -> controlled.create(request(key)));
            return 201;
        } catch (ResponseStatusException exception) {
            return exception.getStatusCode().value();
        }
    }

    private <T> T inTransaction(java.util.function.Supplier<T> action) {
        return new TransactionTemplate(transactionManager).execute(status -> action.get());
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        if (!latch.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for the test interleaving");
        }
    }
}