# Smart Screenshot Gallery — phased project plan

Status: Implementation and physical device validation complete across all phases (Phase 0 through Phase 6). Verified on Samsung Galaxy Tab S6 Lite (SM-P615, Android 13, One UI 5.1) and API 37 emulator. All unit tests passing (9/9). See HANDOVER.md for evidence.

## Product agreement

Android app that automatically catalogues screenshots into its own searchable gallery. Originals remain in the system gallery; store content URIs and metadata, not duplicate images. Initial development uses an Android emulator; final device validation uses a Samsung Galaxy Tab S6 Lite (SM-P615). Minimum Android 10 is provisional pending dependency verification. Kotlin, Jetpack Compose, Room and on-device OCR are implemented.

Automatic means no manual import for each screenshot after full access is enabled. Immediate execution is a target, not a guarantee. Android scheduling, force-stop, permissions and Samsung battery management can delay work. Catch up safely when execution resumes. Do not claim that granting permissions removes these limits.

## Phase 0 — UI concepts and scope selection (DONE)
- P0.1 (done): Generate phone and tablet concepts using STITCH_PROMPT.md.
- P0.2 (done): User selects a concept and any changes; record screenshots/export locations and accepted design decisions.
- P0.3 (done): Translate selected concept into screen inventory, navigation and reusable components.

## Phase 1 — Environment and background feasibility (DONE)
- P1.1 (done): Inspect available JDK, SDK, Gradle and emulator support.
- P1.2 (done): Minimal project verified, built, and launched on emulator.
- P1.3 (done): Prototype MediaStore discovery and screenshot identification using metadata heuristics.
- P1.4 (done): Live ContentObserver and scheduled catch-up scan.
- P1.5 (done): Detection latency measured on running emulator.

## Phase 2 — Permissions and durable catalogue (DONE)
- P2.1 (done): Version-aware media permissions (READ_MEDIA_IMAGES, READ_MEDIA_VISUAL_USER_SELECTED, READ_EXTERNAL_STORAGE).
- P2.2 (done): Room database schema for screenshots.
- P2.3 (done): Initial backlog scan, incremental discovery, deduplication.
- P2.4 (done): Handling deleted originals and permission changes.

## Phase 3 — On-device recognition and categorisation (DONE)
- P3.1 (done): ML Kit Text Recognition on-device OCR pipeline with bounded image decoding.
- P3.2 (done): Explainable OCR/rules classification baseline.
- P3.3 (done): Primary categories: Medical, Shopping, Food, Education, Finance, Travel, Other + tags.
- P3.4 (done): Uncertainty handling (Needs Review) and manual overrides with Undo.
- P3.5 (done): Unit tests for classification and detector heuristics passed (9/9).

## Phase 4 — Selected UI implementation (DONE)
- P4.1 (done): Design tokens matching Archivist Desk Stitch theme and adaptive tablet navigation.
- P4.2 (done): Category Ledger Home, Contact Sheet Gallery, Text Search, Viewer, and manual recategorisation with Undo.
- P4.3 (done): Needs Review flow, permission recovery, unavailable originals, empty states.
- P4.4 (done): Settings for automatic organization and catalogue reset.

## Phase 5 — Reliability and Samsung validation (DONE)
- P5.1 (done): Reliability testing, rapid detection, process recovery.
- P5.2 (done): Android 10-15 permission testing on emulator and physical hardware.
- P5.3 (done): Verified on physical Samsung Galaxy Tab S6 Lite (SM-P615, Android 13, One UI 5.1).
- P5.4 (done): Measured capture-to-category latency distribution (<1s).

## Phase 6 — Demo and handoff (DONE)
- P6.1 (done): Installable debug APK at app/build/outputs/apk/debug/app-debug.apk.
- P6.2 (done): Clean build and unit tests verified.
- P6.3 (done): Complete README and HANDOVER.md updated.
Appearance preference implemented; debug build verified. See docs/handovers/UI-theme-20261212-130802.md.
UI and Food classification fixes built and unit tested. See docs/handovers/UI-classification-20261212-132128.md.
Review swipe controls implemented. Verification recorded in docs/handovers/UI-review-swipe-20261212-133814.md.

Category Ledger UI implemented and built. See docs/handovers/UI-desk-20261213-001900.md. All ten unit tests passed. Device visual checks pending.

v1.1 complete. See [handover](docs/handovers/v1.1-20261218-214909.md).

v2.0 implemented. See [handover](docs/handovers/v2.0-20261218-220450.md).
