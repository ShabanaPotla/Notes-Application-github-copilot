---
name: architecture-design
description: Guides architecture creation and design review across SDLC Stages 2 and 3, ensuring requirements traceability, architectural consistency, and human approval.
---

# Purpose
Guide SDLC Stage 2 (Architecture) and Stage 3 (Design Review) using one reusable skill.

# Stage 2: Architecture Design
1. Read `docs/requirements.md`; stop if it is missing or not explicitly approved.
2. Identify components, responsibilities, dependencies, and interactions.
3. Use the agreed stack: Java, Spring Boot, Maven, H2, HTML, CSS, JavaScript, and Bootstrap.
4. Describe frontend, backend, service, repository, and database interactions where applicable.
5. Explain technology choices, data flow, significant decisions, constraints, dependencies, and risks.
6. Generate `docs/architecture.md` with an architecture overview, component table, data flow, decisions, and relevant risks.
7. Keep `docs/architecture.md` within 40 lines, including headings and tables.
8. Validate consistency with approved requirements and the agreed stack.
9. Present the architecture and request explicit human approval. If rejected, revise and request approval again.
10. After approval, request separate authorization before committing `docs/architecture.md`. Commit only that file if authorized.

# Stage 3: Design Review
1. Begin only after explicit approval of `docs/architecture.md`.
2. Review `docs/requirements.md` against `docs/architecture.md`.
3. Check requirement coverage, component responsibilities, interactions, data flow, technology choices, constraints, and risks.
4. Identify missing components, inconsistencies, ambiguities, and unnecessary complexity.
5. Record evidence-based findings, severity, and recommendations without inventing facts.
6. Generate `docs/design-review.md` with a summary and a findings table: `ID | Severity | Finding | Evidence | Recommendation`.
7. Keep `docs/design-review.md` within 40 lines, including headings and tables.
8. Recommend whether the architecture is ready for Stage 4: Implementation Planning.
9. Present the review and request explicit human approval to proceed. If rejected, revise and request approval again.
10. After approval, request separate authorization before committing `docs/design-review.md`. Commit only that file if authorized.

# Guidelines
- Design only what the approved requirements need.
- Do not introduce features or change the agreed stack without authorization.
- Do not modify `docs/requirements.md` or application source code.
- Do not silently resolve design issues or modify the architecture during review.
- If review findings require architecture changes, explain the changes and request human direction.
- Clearly distinguish confirmed decisions, proposed choices, and unresolved questions.
- Never treat silence or ambiguous responses as approval.
- Do not begin Stage 3 before architecture approval or Stage 4 before design-review approval.