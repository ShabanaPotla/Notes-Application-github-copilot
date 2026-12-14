# Notes Application Implementation Plan

## Preconditions and Scope
Requirements (Gate 1), architecture, and design review (incl. Q-001 = A + D) are approved. Scope: US-001–US-005 only. Existing code under `src/` is reviewed and aligned, not rewritten. Gate 2 is pending; plan approval alone does not authorize code changes. No new dependencies; stack unchanged.

## Implementation Tasks
| Task ID | Task Description | Related Requirement | Files/Components | Completion Criteria |
|---|---|---|---|---|
| T01 | Align persistence and service behavior for create, list/detail, update, delete, and non-whitespace validation; invalid update leaves stored data unchanged | FR-001, FR-003–FR-006; BR-001–BR-003 | Note.java, NoteRequest.java, NoteService.java, NoteRepository.java, application.properties | CRUD persists to H2 file DB; invalid create/update not saved or overwritten; missing note reported |
| T02 | Align REST routes and validation/not-found error responses | FR-001, FR-003–FR-006; NFR-003 | NoteController.java, ApiExceptionHandler.java | Create/list/detail/update/delete return correct status and actionable messages |
| T03 | Align browser UI: single-screen form, list, detail view, empty/success/error messages, delete confirmation and cancel (DR-03: pattern chosen here) | FR-001, FR-003–FR-006; NFR-001 | static/index.html, app.js, styles.css | All flows work; cancel deletes nothing; list refreshes after changes |
| T04 | Duplicate prevention, Option A: client sends a per-submission key; server stores it with a unique constraint; a repeated key returns the original note and creates no second record | FR-002; AC-001; Q-001 | Note.java (key column), NoteRequest.java, NoteService.java, NoteController.java, app.js | Repeated same-key POST yields one record; separate submissions with identical content still create separate notes |
| T05 | Duplicate prevention, Option D: disable Save while a request is in flight | FR-002; AC-001 | app.js, index.html | Save disabled until response; re-enabled after success or error |
| T06 | Add JUnit 5 tests (validation, CRUD, missing note, no mutation on invalid update, repeated-key behavior) and run `mvn test` | FR-001–FR-006; AC-001–AC-005 | NoteServiceTest.java and narrowly required test classes | `mvn test` passes with actual output reported |
| T07 | Define verification of NFR-002 and NFR-006 (DR-02): timed local CRUD check; browsers tested are named in the report | NFR-002, NFR-006 | Verification stage report only; no new test types | Measured times and tested browsers are recorded |

## Dependency Order and Test Scope
T01 → T02 → T03 → T04 → T05 → T06 → T07. T04 includes a schema change (H2 file DB); DR-04 is recorded in the verification notes (file path `./data/notes`, Hibernate `update`). Tests are focused JUnit 5/Maven unit tests; no UI automation or integration-test scope is added.

**Plan Status:** APPROVED by Potla Shabana; Gate 2 granted at 2026-12-14T21:14:31Z for Stage 5 application-code changes.
