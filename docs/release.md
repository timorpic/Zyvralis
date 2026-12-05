# Release Rules

Read `AGENTS.md` first. This file applies only to release work.

Version numbers use the `vYYYY.M.S` format.

| Field | Meaning | Rule |
|:---|:---|:---|
| `YYYY` | Release year | Full 4-digit calendar year from the project's confirmed reference date |
| `M` | Release month | `1`–`12`, no leading zero |
| `S` | Monthly release sequence | Starts at `1` each month, resets across months, no leading zero |

## Reference Date

Take the year from project metadata, a `RELEASE_DATE` value, or explicit user confirmation. Never infer it. If it is missing, ask the user.

## Core Constraints

- Version numbers are globally unique; no leading zeros in any field. Wrong: `v2026.03.1`, `v2026.11.01`.
- Only formal Releases/Tags increment `S`; ordinary commits do not.
- Never trigger a release, create a tag, or push to the remote without explicit user authorization.
- After a successful release build and merged PR, delete local temporary branches. Deleting remote branches requires explicit user authorization.
- Release notes stay short: a handful of bullet points covering user-visible changes; do not dump commit logs or repeat the full feature list. Detailed records live in `TASK.md`.

## Version Progression

- Same month: `v2026.10.1` → `v2026.10.2` → `v2026.10.3`
- New month resets the sequence: `v2026.10.3` → `v2026.11.1`
- New year resets the sequence: `v2026.12.2` → `v2027.1.1`
