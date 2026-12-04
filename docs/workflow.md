# Workflow

Read `AGENTS.md` first. This file covers task execution and document maintenance.

## Before

1. Read `TASK.md`; read other core documents when relevant.
2. Check the Git branch and uncommitted working-tree changes.
3. Fix the task scope, boundaries, and acceptance criteria from the user request and the accepted `TASK.md` entry.
4. Check `TASK.md` for duplicate work or conflicting overwrites.
5. Initialize missing documents only for complex feature work or tasks that need handoff.

## During

1. Follow the existing architecture, standards, and technology choices.
2. Reuse existing implementations; keep changes inside the task scope.
3. Update `TASK.md` at three checkpoints: start, blocker, completion. Do not update it after every command.
4. Report blockers, conflicts, and out-of-scope issues.

## After

1. Run the builds and tests required by the task.
2. Record actual changes, verification data, and known limitations.
3. Update `TASK.md` and `TODO.md`; leave changes in the working tree.
4. Do not mark unfinished work `COMPLETED`.
5. Do not commit, push, or release without authorization.

## Document Initialization

Create missing documents at the repository root only for complex feature work or tasks that need handoff. Initialize the empty skeleton; never invent facts, requirements, decisions, or results. Leave unknown sections empty or `To be confirmed`. Continue the task after initializing.

Baselines:

- `MEMORY.md`: project background, confirmed decisions, key constraints.
- `DESIGN.md`: technical architecture, design principles, technology choices.
- `TODO.md`: confirmed task list; empty list when none.
- `TASK.md`: current task, status, modified files, verification results, next step.
- `ROADMAP.md`: stage goals, milestones, plan; empty structure when none.

## Maintenance

`TODO.md`

- Record only confirmed facts, plans, and tasks.
- Keep status aligned with actual progress.

`TASK.md`

- Record the current task's goal, scope, acceptance criteria, and status.
- Record progress, files involved, verification results, open issues, and branch state.
- Keep changes in the working tree; do not commit them separately without authorization.
- Refresh `TODO.md` when a task completes.

Status values: `PENDING`, `IN_PROGRESS`, `BLOCKED`, `COMPLETED`.

`MEMORY.md` / `DESIGN.md` / `ROADMAP.md`

- Update only when confirmed information changes.
- Preserve valid historical decisions.
- Long-term decisions go in `MEMORY.md`; design changes in `DESIGN.md`; plan iterations in `ROADMAP.md`.

## Conflicts

If documents conflict and the repository cannot resolve it, ask the user. Do not infer.
