# Notes Application Architecture

## Summary
A layered Spring Boot monolith provides REST CRUD APIs and serves a static HTML/CSS/JavaScript/Bootstrap UI. Spring Data JPA persists notes in H2.

| Component | Responsibility | Interactions |
|---|---|---|
| Static web UI | Create, view, edit, confirm-delete, and display states | Calls REST API; updates DOM |
| REST controller | Receive HTTP requests and apply request validation | Calls note service |
| Note service | Enforce CRUD, trimming, validation, and missing-record behavior | Calls JPA repository |
| JPA repository | Perform note CRUD and ordered retrieval | Reads/writes H2 |
| H2 database | Persist notes in the project runtime | Used by JPA |

## Technology Choices
- Java 21 and Spring Boot 3.4.4 for the approved Java/Maven backend stack.
- Spring Web, Bean Validation, and Spring Data JPA for APIs, validation, and persistence.
- H2 file mode for local durable storage.
- HTML, CSS, JavaScript, and Bootstrap for the approved browser UI.
- Maven for build and JUnit 5 test execution.

## Data Flow
`Browser -> REST Controller -> Note Service -> JPA Repository -> H2`  
Responses return in the reverse direction as JSON; JavaScript refreshes the UI after mutations.

## Significant Decisions
- CRUD resource: `/api/notes`, with ID-based update/delete operations.
- Title and description are mandatory, trimmed, and limited to the entity constraints.
- Invalid create/update operations stop before repository mutation.
- Missing update/delete resources return not-found errors; delete UI requires confirmation.
- List retrieval reflects create/update/delete state and supports an empty-state message.

## Risks and Constraints
- Single-user H2/file usage; no authentication or multi-user isolation is included.
- H2 locking may affect concurrent application processes.
- `Q-001` repeated-submission semantics and `Q-002` exact API/UI text remain open, not silently resolved.
- No search feature is included because it is outside the Confluence-approved requirements.

**Approval Status:** APPROVED. Gate 2 is true.