# Notes Application Design Review

## Summary
The layered architecture covers the five approved Confluence stories and separates UI, API, business, persistence, and H2 responsibilities.

## Findings
| ID | Severity | Finding | Evidence | Recommendation |
|---|---|---|---|---|
| DR-001 | Medium | Duplicate create semantics are open | Q-001 is unresolved | Define repeated submission as a second POST; do not silently deduplicate by title/content |
| DR-002 | Medium | Exact API/UI error text is open | Q-002 is unresolved | Use HTTP status and concise UI messages without inventing a contract |
| DR-003 | Low | H2 single-instance constraint is documented | Architecture risk section | Keep file H2 and prohibit concurrent application instances |
| DR-004 | Low | Entity limits affect UI and validation | Architecture significant decisions | Preserve existing 200/10000 limits consistently |

## Open Issues
| ID | Issue | Impact | Status |
|---|---|---|---|
| OI-001 | Repeat-submit behavior definition | FR-002 verification | Open; record as outside confirmed acceptance detail |
| OI-002 | Exact success/error wording | UI/API consistency | Open; use clear status-based messages |

## Readiness
No evidence-based finding requires architecture redesign. The design is ready for Stage 4 planning with JUnit/Maven tests and no search feature beyond the approved requirements.

**Approval Status:** APPROVED for Stage 4.