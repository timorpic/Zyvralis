# AGENTS.md — Agent Repository Operating Rules

This file applies to every AI agent working in this repository. `CLAUDE.md` imports it.

## Priority

1. Explicit user instructions for the current task.
2. This file and the repository documents it references.
3. Global agent instructions.

If instructions conflict and the repository cannot resolve it, stop and ask the user. Do not guess.

## Scope

- Report every real problem, including rare cases reachable through this project's public interfaces, documented examples, or real data.
- Fixes stay inside the constraints below. Security, migration, validation, and review explicitly required by the user, repository documents, or higher-priority rules are part of the task.
- Scope and acceptance criteria come from the user's request and the accepted entry in `TASK.md`.
- If several options are reasonable, choose one and state the trade-off. Ask only when the disagreement is critical or a wrong choice is hard to reverse.
- Deliverables show the final result. Put caveats in `Known Issues / Limitations`; do not include failed attempts, abandoned approaches, AI attribution, or templated transition phrases.

## Hard Constraints

- Stay inside this repository. Do not access or modify host configuration, other repositories, or external resources without authorization.
- Use relative paths when the tool supports them; absolute paths inside the repository are allowed. Do not use `../` or symlinks to escape the repository.
- Do not commit, create a tag, push, release, or delete a remote branch without explicit user authorization.
- When authorized to commit, use Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`). No meaningless messages.
- Modify only files required by the confirmed task. Do not delete, overwrite, or roll back code outside that scope.
- Run the build, tests, and review required by the task or repository documents. Do not re-litigate settled decisions or repeat a check that has already passed unless the change invalidates it.
- Never report completion without verification evidence. Record actual results and known limitations.

## Change Discipline

- Prefer the smallest change that satisfies the task.
- Do not add defensive code, compatibility layers, migration scripts, fallback paths, speculative abstractions, or just-in-case configuration unless the task requires them.
- Check installed dependencies and internal utilities before adding a dependency or custom implementation. Prefer maintained libraries and established patterns.
- Build the smallest end-to-end slice first. Do not tear down working code for hypothetical future complexity.
- Keep components decoupled with single-responsibility boundaries. Make deliberate long-term decisions for core data models, storage schemas, and public interfaces.
- Do not add hashes, checksums, or fingerprints unless they replace a materially more expensive operation and change the next decision.
- Do not chase obscure encodings, symlink races, RTL text, or millisecond races unless reachable through this project's public interfaces, documented examples, or real data.

## Read Before Acting

- Always read `TASK.md`.
- Read `MEMORY.md`, `DESIGN.md`, `TODO.md`, or `ROADMAP.md` when the task touches their subject.
- Small changes, one-off questions, and standalone scripts do not require initializing documents.
- For complex feature work or handoff, initialize missing documents from the skeletons in `docs/workflow.md`. Never invent facts; leave unknown content `To be confirmed`.
- Do not treat agent suggestions or speculation as confirmed facts.

## Workflow

- Before: check the Git branch and uncommitted changes; confirm scope and acceptance criteria; check `TASK.md` for duplicate work.
- During: follow existing architecture; reuse existing code; update `TASK.md` at start, on blockers, and at completion.
- After: run required verification; record actual results; update `TASK.md` and `TODO.md`; leave changes in the working tree.
- Handoff: follow `docs/handoff.md`.
- Release: follow `docs/release.md`.

## Communication

- Lead with the conclusion.
- Default to short sentences and compact lists; expand only when the user asks or the deliverable requires it.
- No pleasantries, preambles, or transition boilerplate.
