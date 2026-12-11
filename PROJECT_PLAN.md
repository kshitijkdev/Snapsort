# Smart Screenshot Gallery — phased project plan

Status: planning complete; Category Ledger selected with search and contact-sheet browsing. P1.1 environment inventory complete. P1.2 has a minimal scaffold. Debug APK build verified; emulator launch pending. See HANDOVER.md for evidence.

## Product agreement

Android app that automatically catalogues screenshots into its own searchable gallery. Originals remain in the system gallery; store content URIs and metadata, not duplicate images. Initial development uses an Android emulator; final device validation uses a Samsung Galaxy Tab S6 Lite (generation and OS unknown). Minimum Android 10 is provisional pending dependency verification. Kotlin, Jetpack Compose, Room and on-device OCR are proposed, not installed or pinned yet.

Automatic means no manual import for each screenshot after full access is enabled. Immediate execution is a target, not a guarantee. Android scheduling, force-stop, permissions and Samsung battery management can delay work. Catch up safely when execution resumes. Do not claim that granting permissions removes these limits.

## Phase 0 — UI concepts and scope selection

- P0.1 (export reviewed; device-specific visual validation pending): Generate phone and tablet concepts using STITCH_PROMPT.md.
- P0.2 (done; delegated selection recorded in docs/ANDROID_UI.md): User selects a concept and any changes; record screenshots/export locations and accepted design decisions.
- P0.3 (done; screen and component specification in docs/ANDROID_UI.md): Translate selected concept into screen inventory, navigation and reusable components.
- Exit: approved direction with loading, empty, denied-access and uncertain-classification states specified.
- Gate: wait for user selection before implementing the app UI. Current task is planning, not authorisation to build every phase now.

## Phase 1 — Environment and background feasibility

- P1.1: Inspect available JDK, SDK, Gradle and emulator support; verify current official Android documentation; pin compatible versions. Record exact commands and limitations.
- P1.2: Create a minimal Android project and prove it builds and launches.
- P1.3: Prototype MediaStore discovery and screenshot identification using metadata heuristics; handle device-dependent naming and avoid treating every image as a screenshot.
- P1.4: Compare media-change-triggered jobs and a live ContentObserver; add a catch-up scan. Do not treat the activity screenshot-detection API as a global listener. Do not assume a permanent foreground service is allowed.
- P1.5: Measure detection latency with app foregrounded, backgrounded and process recreated; document force-stop and battery restrictions separately.
- Exit: evidence that screenshots created outside the app can be discovered and queued automatically, with measured limitations. If the environment lacks an emulator, deliver reproducible local setup instructions and mark device tests blocked, not passed.

## Phase 2 — Permissions and durable catalogue

- P2.1: Implement first-run explanation and version-aware media permissions. Full automatic coverage requires access to relevant screenshots; partial access must be shown honestly.
- P2.2: Room schema: media URI/ID and volume, timestamps, category, tags, OCR text, processing state, classifier version and manual override.
- P2.3: Initial backlog scan, incremental discovery, deduplication by media identity, durable queue and retry handling.
- P2.4: Handle revoked access, deleted originals, missing files and interrupted scans. Revocation must not falsely mark all inaccessible items deleted.
- Exit: restarting work creates no duplicate catalogue entries, resumes pending work and reports unavailable originals correctly.

## Phase 3 — On-device recognition and categorisation

- P3.1: OCR pipeline with bounded image decoding and one-at-a-time processing for tablet memory constraints. Define initial supported languages and model download/offline behaviour.
- P3.2: Establish an explainable OCR/rules baseline, then evaluate visual signals for low-text screenshots. Generic image labels alone do not establish medical/document categories.
- P3.3: Primary categories: Medical, Shopping, Food, Education, Finance, Travel, Other. Use tags such as Document, Prescription, Receipt and Ticket for overlapping concepts.
- P3.4: Add uncertainty handling and manual corrections; manual overrides survive automatic reprocessing. Do not label rule scores as calibrated probabilities.
- P3.5: Evaluate on labelled, consented or synthetic examples with held-out samples. Report per-category precision/recall, confusion matrix, review rate and processing latency. Keep duplicate/near-duplicate examples out of both train and test partitions.
- Exit: reproducible baseline results and known failure cases, with evidence-based thresholds. Training a custom classifier is a later improvement if baseline results justify it.

## Phase 4 — Selected UI implementation

- P4.1: Implement approved design tokens and adaptive phone/tablet navigation.
- P4.2: Dashboard/category gallery, screenshot viewer, text search, filters and manual recategorisation with undo.
- P4.3: Needs review, processing status, initial scan, permission recovery, unavailable originals and empty/error states.
- P4.4: Settings for automatic organisation and local catalogue reset; resetting the catalogue must not delete screenshots.
- Exit: complete flows work with real catalogue data, accessible labels and large text. Category counts and status labels reflect actual state.

## Phase 5 — Reliability and Samsung validation

- P5.1: Test rapid screenshot bursts, offline use, rotation, large backlog, low memory and queue interruption.
- P5.2: Test current Android permission behaviour plus oldest supported emulator version where available.
- P5.3: Test on the Tab S6 Lite: backgrounding, screen lock, reboot, battery saver, permission revocation and force-stop/reopen recovery. Record exact device and OS.
- P5.4: Measure capture-to-category latency distribution and battery/memory impact; tune batching and retries.
- Exit: documented results distinguish emulator evidence from Samsung evidence; unresolved issues have reproducible steps.

## Phase 6 — Demo and handoff

- P6.1: Produce installable debug APK, source, setup guide and short demo scenario; label debug build clearly.
- P6.2: Run clean build and relevant checks; record exact commands and artifact locations.
- P6.3: Complete README, known limitations and current HANDOVER.md; preserve code and checkpoints in a repository or durable source archive.
- Exit: another agent/developer can build, install and continue from the written instructions. Public publishing and store submission are separate work.

## Completion rule for every task

Each Pn.n task needs implementation/deliverable, appropriate verification, updated status, an individual handover snapshot, and refreshed HANDOVER.md. Follow AGENTS.md. A task is not done if its handover is missing. Blocked work must remain blocked. Do not wait until the context limit is imminent to checkpoint.

## Reference starting points — recheck during implementation

- https://developer.android.com/training/data-storage/shared/media
- https://developer.android.com/reference/android/app/job/JobInfo.Builder
- https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
- https://developers.google.com/ml-kit/vision/text-recognition/v2/android

These are investigation entry points, not proof that the proposed implementation has been tested.


