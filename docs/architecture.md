# Notes Application Architecture

## Overview
Layered Spring Boot monolith for the approved single-user local scope (US-001–US-005). A browser UI calls a JSON HTTP API; the API delegates to a service and repository backed by an embedded H2 database.

## Components
| Component | Responsibility | Interactions |
|---|---|---|
| Browser UI (HTML/CSS/JS/Bootstrap) | Single-screen create/edit form, note list with details, delete confirmation, empty/success/error messages (FR-001, 003–006; NFR-001) | Calls REST API via fetch; renders responses |
| Web/API layer (controller + exception handler) | Map HTTP routes to note operations; translate validation and not-found failures into error responses | UI; Note service |
| Note service | Orchestrate CRUD; enforce non-blank title/description; report missing notes; leave stored data untouched on invalid update (BR-001, BR-002) | API layer; repository |
| Persistence repository (Spring Data JPA) | Read/write Note entities | Service; H2 |
| H2 database | Local persistent note storage (D-001) | Repository |

## Technology Choices
- **Mandated:** Java, Spring Boot, Maven, H2, HTML, CSS, JavaScript, Bootstrap.
- **Design choices (not mandated by requirements):** Spring Web (REST/JSON), Bean Validation, Spring Data JPA, JUnit 5 for tests. They keep UI, rules, and storage separated (NFR-004).
- H2 in file mode so notes survive restarts (FR-001, FR-003).

## Data Flow and Decisions
- Write: UI → API → service validation → repository → H2 → response → UI shows message and reloads list.
- Read: UI → API → service → repository → H2 → current notes or empty list; selecting a note shows full details.
- Delete runs only after UI confirmation; cancel sends no request (BR-003).
- Errors return structured messages rather than failing, so invalid input never crashes the app (NFR-003).
- Static UI files are served by Spring Boot; no separate frontend server.

## Constraints and Risks
- Local, single-user; no authentication, sharing, attachments, or cloud sync (C-001).
- **Q-001 unresolved:** how "the same request" is identified is undecided. No dedupe mechanism is designed; FR-002 is flagged as blocked until a human decides. Content-based dedupe could wrongly reject distinct notes.
- Verify ≤2s operations (NFR-002) and desktop-browser support (NFR-006) during verification.

**Approval status:** APPROVED by Potla Shabana at 2026-12-14T21:09:05Z.
