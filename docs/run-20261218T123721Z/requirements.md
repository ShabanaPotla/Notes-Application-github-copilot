# Notes Application Requirements

## Scope and Sources
Single-user local CRUD web application. Sources: Confluence project page 4194305 and US-001–US-005 (8355841, 8552449, 8355867, 8355875, 8355883). Stack: Java, Spring Boot, Maven, H2, HTML, CSS, JavaScript, Bootstrap.

## User Stories
| ID | Title | Description | Priority | Source |
|---|---|---|---|---|
| US-001 | Create a New Note | Create a note with title and description | High | 8355841 |
| US-002 | View All Notes | View saved notes and individual details | High | 8552449 |
| US-003 | Update an Existing Note | Edit and save an existing note | High | 8355867 |
| US-004 | Delete an Existing Note | Confirm and remove an existing note | Medium | 8355875 |
| US-005 | Validate Note Input | Prevent incomplete or whitespace-only notes | High | 8355883 |

## Functional Requirements
| ID | Requirement | Story | Priority |
|---|---|---|---|
| FR-001 | Create a note only with valid, non-blank title and description | US-001 | High |
| FR-002 | Prevent duplicate records from repeated submission of the same create request | US-001 | High |
| FR-003 | Display all notes, each title, and selected complete details; show empty state | US-002 | High |
| FR-004 | Refresh list after create, update, or delete | US-002 | High |
| FR-005 | Edit title/description; validate and persist valid updates only | US-003 | High |
| FR-006 | Return an appropriate error for a missing note; never overwrite data with invalid updates | US-003 | High |
| FR-007 | Request confirmation, delete on confirm, preserve on cancel, and handle missing notes | US-004 | Medium |
| FR-008 | Reject empty/whitespace title or description and allow correction/re-submission | US-005 | High |
| FR-009 | Show success/error/empty-state messages and persist notes in H2 | US-001–US-005 | High |

## Non-Functional Requirements
| ID | Category | Requirement | Acceptance Measure |
|---|---|---|---|
| NFR-001 | Usability | Simple, discoverable interface | Create/view/update/delete are accessible |
| NFR-002 | Performance | Common operations complete within 2 seconds locally | Normal local timing meets limit |
| NFR-003 | Reliability | Invalid input/missing records do not crash or corrupt data | Negative tests pass |
| NFR-004 | Data Integrity | Updates/deletes affect only the intended valid record | Unit tests verify unchanged invalid records |
| NFR-005 | Compatibility | Support modern desktop browsers | Core flows work in a current browser |

## Acceptance Criteria
| Story | Criterion | Given | When | Then |
|---|---|---|---|---|
| US-001 | AC-001 | Valid fields | Create submitted once | One note is saved and listed |
| US-001/5 | AC-002 | Empty/whitespace fields | Create submitted | No record is created; validation message appears |
| US-002 | AC-003 | Saved or no notes | List/details requested | Titles/details or empty state are displayed |
| US-003 | AC-004 | Existing valid note | Valid update submitted | Database and list show update; success appears |
| US-003/5 | AC-005 | Missing/invalid update | Update submitted | Existing data remains unchanged; error appears |
| US-004 | AC-006 | Existing note | Confirm/cancel delete | Confirm removes record; cancel preserves it |
| US-004 | AC-007 | Missing note | Delete attempted | Appropriate error appears; no crash |

## Business Rules and Open Questions
| Rule ID | Rule | Validation |
|---|---|---|
| BR-001 | Title and description are mandatory and whitespace-only is invalid | Trimmed values are non-empty |
| BR-002 | Invalid create/update never persists a record or overwrites valid data | Repository mutation occurs only after validation |
| BR-003 | Delete requires confirmation | Cancel performs no mutation |

| ID | Question | Impact | Status |
|---|---|---|---|
| Q-001 | What exactly constitutes repeated submission for duplicate prevention? | FR-002 implementation | Open |
| Q-002 | Confirm REST response codes and exact UI success text? | API/UI consistency | Open |

## Traceability
| Story | Requirements | Acceptance Criteria |
|---|---|---|
| US-001 | FR-001, FR-002, FR-009 | AC-001, AC-002 |
| US-002 | FR-003, FR-004, FR-009 | AC-003 |
| US-003 | FR-004, FR-005, FR-006, FR-009 | AC-004, AC-005 |
| US-004 | FR-004, FR-007, FR-009 | AC-006, AC-007 |
| US-005 | FR-008, FR-009 | AC-002, AC-005 |

**Approval Status:** APPROVED. Gate 1 is true. Approved by Potla Shabana on 2026-12-18T13:08:33+05:30 from the provided Confluence page and US-001–US-005 content.
