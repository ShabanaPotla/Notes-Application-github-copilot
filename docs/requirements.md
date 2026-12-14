# Notes Application Requirements
Scope: single-user local notes CRUD; no auth, sharing, attachments, cloud sync. Source: Confluence 4194305 + US-001–005.
## User Stories
| ID | Title | Description | Source |
|---|---|---|---|
| US-001<br>US-002<br>US-003<br>US-004<br>US-005 | Create a New Note<br>View All Notes<br>Update an Existing Note<br>Delete an Existing Note<br>Validate Note Input | Create note with title/description<br>List notes; view full details<br>Edit title/description<br>Delete after confirmation<br>Reject empty/whitespace input | 8355841 (High)<br>8552449 (High)<br>8355867 (High)<br>8355875 (Medium)<br>8355883 (High) |
## Functional Requirements
| ID | Requirement | Related Story | Priority |
|---|---|---|---|
| FR-001<br>FR-002<br>FR-003<br>FR-004<br>FR-005<br>FR-006 | Create option; enter title+description; save valid note to H2; success message; note appears in list<br>No duplicate records from repeated submission of the same request<br>List all notes from H2 with titles in organized format; select for full details; empty-state message; refresh after changes<br>Edit shows existing values; validate; save to H2; success; list updated; error if note missing; invalid update never overwrites<br>Delete option with confirmation; confirm removes from H2; cancel leaves unchanged; success; handle nonexistent note<br>Reject empty/whitespace title and description with messages; never save invalid; allow correction/resubmit; no crash | US-001<br>US-001<br>US-002<br>US-003<br>US-004<br>US-005 | High<br>High<br>High<br>High<br>Medium<br>High |
## Non-Functional Requirements
| ID | Category | Requirement | Acceptance Measure |
|---|---|---|---|
| NFR-001<br>NFR-002<br>NFR-003<br>NFR-004<br>NFR-005<br>NFR-006 | Usability<br>Performance<br>Reliability<br>Maintainability<br>Data Integrity<br>Compatibility | Simple, user-friendly UI<br>Common ops within 2s locally<br>Invalid input causes no crash<br>Modular code<br>No unintended modify/delete<br>Modern desktop browsers | Core CRUD on one screen<br>Measured ≤2s<br>Invalid requests return errors<br>Layered structure<br>Only targeted record changes<br>Core flows work in current browsers |
## Acceptance Criteria
| Story ID | Criterion ID | Given | When | Then |
|---|---|---|---|---|
| US-001<br>US-002<br>US-003<br>US-004<br>US-005 | AC-001<br>AC-002<br>AC-003<br>AC-004<br>AC-005 | Valid title/description<br>Notes exist or none<br>Existing or missing note<br>Existing or nonexistent note<br>Blank/whitespace field | User saves<br>Opens list / selects note<br>Edits valid/invalid<br>Confirms/cancels delete<br>Submits, then corrects | Stored in H2, success, listed; repeat creates one record<br>Titles or empty message; full details on select<br>Valid saved; missing → error; invalid keeps old data<br>Confirm removes; cancel unchanged; nonexistent → error<br>Message shown, not saved, corrected resubmit succeeds |
## Business Rules
| Rule ID | Rule | Validation |
|---|---|---|
| BR-001<br>BR-002<br>BR-003 | Title/description mandatory; whitespace invalid<br>Invalid update must not overwrite valid data<br>Deletion requires confirmation | Reject blank/whitespace<br>Stored note unchanged after rejection<br>Cancel deletes nothing |
## Dependencies and Constraints
| ID | Type | Description | Impact |
|---|---|---|---|
| D-001<br>C-001 | Dependency<br>Constraint | Stack: HTML/CSS/JS, Java, H2, Maven<br>Local single-user; no auth, sharing, attachments, cloud sync | Persist in H2<br>Out of scope |
## Open Questions
| ID | Question | Impact | Status |
|---|---|---|---|
| Q-001 | How is "the same request" identified (retry/idempotency key vs identical content)? | FR-002 | Open; source gives outcome only |
## Traceability
| Story ID | Requirement IDs | Acceptance Criteria IDs |
|---|---|---|
| US-001<br>US-002<br>US-003<br>US-004<br>US-005 | FR-001, FR-002, FR-006<br>FR-003<br>FR-004, FR-006<br>FR-005<br>FR-006 | AC-001<br>AC-002<br>AC-003<br>AC-004<br>AC-005 |
**Approval Status:** APPROVED by Potla Shabana for Gate 1 at 2026-12-14T20:33:14Z. Q-001 open; must not be invented.
