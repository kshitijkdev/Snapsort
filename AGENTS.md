# Working-agent instructions — Smart Screenshot Gallery

Place this file at the Android repository root when implementation begins, alongside PROJECT_PLAN.md and HANDOVER.md. These instructions govern this project, subject to the user's latest directions and higher-priority instructions.

## Start or resume

1. Read AGENTS.md, PROJECT_PLAN.md and HANDOVER.md in that order.
2. Inspect actual files, repository status and recent commits. Confirm that the handover matches the workspace; never assume a branch, SDK or artifact exists.
3. Resume the first unfinished authorised task. Preserve completed work and user edits. Ask only for missing decisions that block the task.
4. UI selection is pending. Do not implement a guessed UI or claim a design is approved.

## Mandatory handover after EVERY task

A task is a bounded plan item such as P1.2, not an entire phase. After each completed task:

1. Write a new human-readable Markdown snapshot at docs/handovers/<task-id>-<YYYYMMDD-HHMMSS>.md. Use timestamps with an explicit timezone inside the file. Never overwrite an earlier snapshot.
2. Update root HANDOVER.md to the latest factual state and link the new snapshot.
3. Update task status in PROJECT_PLAN.md (pending / in progress / blocked / done), including verification evidence.
4. Preserve source and documentation together. Use a coherent local git commit when an existing workflow permits; do not push, publish or create external resources without appropriate authorisation. Otherwise preserve a durable source archive, not only a narrative.
5. Confirm the handover files exist and agree with the actual workspace before reporting completion.

Also checkpoint before a long operation, tool/environment change, context exhaustion or agent switch. Record partial tasks as partial. Do not rely on a last-minute message surviving. If storage or tools fail, explicitly report the unsaved state and provide recovery information.

## Required snapshot / HANDOVER.md structure

- Project goal and agreed constraints.
- Updated timestamp and task ID/status.
- Repository location, branch, current commit and uncommitted changes, or explicitly 'not available'.
- Completed work: concrete changes and affected paths.
- Verification: exact commands, outcomes, device/API details, relevant log/artifact paths. Distinguish tested, inferred and untested.
- Decisions and their brief engineering rationale; unresolved choices.
- Current blockers, failures and reproducible steps.
- Remaining work, ordered by task ID.
- Exact next action, with commands only if verified; include expected outcome.
- Environment/setup: tool versions, build/run instructions and configuration names. Never include credentials or sensitive screenshot text.
- Artifact/source locations and latest snapshot link.

Keep this an operational record of decisions and evidence, not a private reasoning transcript. A new agent must be able to continue without chat history.

## Engineering constraints

- Own-app gallery only for MVP; no automatic movement, copying or deletion of original screenshots.
- On-device processing by default; no screenshot upload to external services without explicit user agreement.
- Media-change triggers are a hypothesis to validate on supported OS/device combinations. No unconditional 'instant' or 'always running' promise.
- Avoid accessibility or screen-capture permission workarounds for routine media indexing.
- Handle partial/revoked permissions, interrupted jobs, stale URIs and manual corrections.
- Keep screenshots and extracted medical/financial text out of logs and source control. Use synthetic fixtures where possible.
- Verify current official API and dependency requirements during setup. Never claim an emulator or device test ran if it did not.
- Test meaningful failure modes and acceptance criteria. Do not add tests that merely repeat implementation.
- No parallel agents are required by this plan. If work is explicitly delegated later, each worker must supply its own handover; the integrating agent maintains the canonical HANDOVER.md.