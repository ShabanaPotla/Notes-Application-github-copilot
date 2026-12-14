# Notes Application Code Review

## Summary
Reviewed `src/main` and `NoteServiceTest.java` against approved requirements, architecture, design review (Q-001 = A + D) and plan T01–T07. Layering matches the architecture; CRUD, whitespace validation, no overwrite on invalid update, confirm-delete, and key-based duplicate prevention are implemented. No Critical findings. Test evidence: initial `mvn test` → 16 run, 0 failures; after fixes → 21 run, 0 failures, 0 errors, BUILD SUCCESS (unit tests only; service layer mocked). Fixes for RV-01–RV-04 applied after authorization (see below).

## Review Findings
| ID | Severity | File | Finding | Recommendation | Status |
|---|---|---|---|---|---|
| RV-01 | High | .gitignore (repo root) | `data/notes.mv.db` (live note data) is not ignored; `git status` lists `data/` as untracked, so it could be committed/pushed at Gate 3. `docs/_backup-*` is also untracked | Add `data/` to .gitignore (and decide whether to keep or ignore `docs/_backup-*`) before any commit | Fixed (authorized) |
| RV-02 | Medium | ApiExceptionHandler.java, NoteRequest.java | Bean Validation returns the default text "must not be blank" with no field name, so the user cannot tell whether title or description is missing (US-005 AC4) | Prefix with the field name or set explicit `@NotBlank` messages ("Title is required") | Fixed (authorized) |
| RV-03 | Medium | NoteService.java, app.js | A retry reuses the key. If the first POST succeeded but the response was lost, and the user edits text before retrying, the original note is returned with a success message and the edit is silently dropped | Regenerate the key when the form fields change (UI) | Fixed (authorized) |
| RV-04 | Medium | ApiExceptionHandler.java | `handleConflict` maps every `DataIntegrityViolationException` to "This request was already submitted", which is wrong for other integrity errors | Narrow to the request-key constraint or use a neutral message | Fixed (authorized) |
| RV-05 | Low | NoteServiceTest.java, ApiExceptionHandler.java | The concurrent same-key path (unique constraint → 409), controller validation, and UI behavior have no tests; API/UI/integration tests are out of approved scope | Accept as a limitation; report in Verification | Accepted |
| RV-06 | Low | docs/requirements.md | Q-001 still reads Open although the design review records A + D (file is Gate-1 protected) | Record in PR notes; re-authorize an edit only if desired | Accepted |
| RV-07 | Low | index.html | Bootstrap, Bootstrap Icons and Inter load from CDNs; the UI degrades offline | Note as a limitation; bundle locally only if requested | Accepted |

## Recommendation
RV-01 to RV-04 fixed with authorization; `mvn test` rerun: 21 run, 0 failures, 0 errors, BUILD SUCCESS (added ApiAndRequestValidationTest, 5 tests). `docs/_backup-*` remains untracked; exclude it from any commit. Ready for Stage 7.

**Approval status:** PENDING human approval to proceed to Stage 7.
