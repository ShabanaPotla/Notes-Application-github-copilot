# Notes Application Design Review

## Summary
Reviewed `docs/requirements.md` (Gate 1 approved) against `docs/architecture.md` (approved). All approved decisions are preserved unchanged. Coverage is complete for FR-001, FR-003–FR-006 and NFR-001–006. **FR-002 (duplicate prevention) is not designed because Q-001 is unresolved.** No architecture changes are proposed.

## Findings
| ID | Severity | Finding | Evidence | Recommendation |
|---|---|---|---|---|
| DR-01 | High | FR-002/AC-001 duplicate prevention has no design | Requirements Q-001 open; architecture Risks section defers it | Human decision on Q-001 (options below) before it is designed or planned |
| DR-02 | Medium | NFR-002 (≤2s) and NFR-006 (browsers) have no verification method | Architecture defers both to "verification" | Define in the plan: timed local CRUD check; named browsers to test |
| DR-03 | Low | US-002 "select a note to view details" not specific (separate view vs inline) | Architecture: "selecting a note shows full details" | Plan chooses a pattern; either satisfies AC-002 |
| DR-04 | Low | H2 file location and schema creation not stated | Architecture: "H2 in file mode" only | Record in the plan; keep within existing stack |
| DR-05 | Info | Structure is sound; no unnecessary components | 5 components map 1:1 to the layers approved | None |

## Q-001 Options (proposal only — NOT decided)
| Option | Mechanism | Advantages | Disadvantages |
|---|---|---|---|
| A | Client generates a unique key per form submission; POST sends it; server stores it with a unique constraint and returns the original note on a repeat | Matches "same request" literally; retries are safe; identical notes created separately still work | Adds a column, UI and API change; key lifetime must be defined |
| B | Reject/return existing note when title+description match an existing note | Simplest; no UI change | Blocks legitimate identical notes; defines "same request" as "same content", which the source does not say |
| C | Content match within a short time window (e.g. a few seconds) | Catches double-clicks without blocking later identical notes | Arbitrary window; hidden, hard-to-test behavior; weak against slow retries |
| D | UI-only guard: disable Save while a request is in flight | Smallest change; no schema impact | Does not protect API retries, refresh-resubmits, or other clients; only partially meets AC-001 |

**Recommendation:** Option A, optionally paired with D for immediate feedback. Not applied; awaiting your decision.

## Readiness
Ready for Stage 4. **Q-001 decision (human):** Option A (client-generated per-submission key, server unique constraint) plus Option D (UI disables Save while a request is in flight). Options B and C are rejected. The requirements document is Gate-1 protected and still lists Q-001 as open; this decision is recorded here.

**Approval status:** APPROVED by Potla Shabana at 2026-12-14T21:12:48Z, including Q-001 = A + D.
