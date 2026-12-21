# Junebug Development Roadmap

**Project:** Junebug Android Emulator Frontend
**Repository:** dizzyvy/Junebug
**Primary branch:** `main`

## Vision and purpose

Build Junebug into a polished, reliable emulator frontend for phones, tablets, and Android TV. Prioritize everyday usability, dependable game and save management, consistent platform experiences, and accurate compatibility. Improve existing functionality before adding complexity, and preserve Junebug's identity, architecture, and current features.

This roadmap turns the product improvement plan into a tracked sequence of independently reviewable tasks. It guides priorities; it is not authorization to implement all tasks at once. Work on one clearly defined task at a time, review it before starting dependent work, and add newly discovered work separately.

## Task statuses

- **NOT STARTED** — No implementation work is recorded for this task.
- **IN PROGRESS** — Some relevant implementation exists or work has begun, but the task's acceptance criteria are not all met.
- **IMPLEMENTED — NOT VERIFIED** — The requested implementation is present, but required validation or evidence is incomplete.
- **VERIFIED** — Acceptance criteria are met and the recorded evidence supports the result, including authorized validation where appropriate.
- **BLOCKED** — Work cannot proceed until a stated technical or external dependency is resolved.
- **DEFERRED** — Deliberately postponed; record the reason and revisit conditions.

**Current task totals (20):** 1 IN PROGRESS; 18 IMPLEMENTED — NOT VERIFIED; 0 NOT STARTED; 1 BLOCKED; 0 VERIFIED; 0 DEFERRED.

Existing source is evidence of implementation, not proof that a task meets its acceptance criteria. Source inspection alone never qualifies a task as VERIFIED. Record verification evidence on the task: relevant behavior reviewed, platforms covered, and the appropriate validation actually performed with its result. For behavior changes, record runtime or UI validation; where compilation, tests, lint, packaging, or merged-manifest checks apply, record the authorized GitHub Actions workflow and result. For research or planning tasks, record the concrete findings that satisfy the acceptance criteria. Do not claim validation that was not run. Follow the repository's `AGENTS.md`, including its cloud-only Android validation and Git authorization rules.

## Phase 1 — Polish Existing Functionality

**Objective:** Make practical, noticeable improvements to everyday flows while preserving existing behavior. This phase is the first priority.

### P1-01 — Search experience improvements

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Improve the existing library search on mobile and Android TV: clear or modify queries easily, explain empty results and search scope, preserve useful query state when navigating back, and support keyboard and remote interaction.
**Acceptance criteria:** Users can understand what is being searched; no-match results are explicit and offer a clear recovery path; query control is easy to discover; search state behaves appropriately on return; existing results and navigation remain intact on mobile and TV.
**Dependencies/blockers:** Extend existing search screens, view models, and query path; review both platform implementations before changing behavior.
**Audit and implementation evidence:** Mobile search retains the query when returning to the screen, offers a labeled clear control, describes the search scope, and shows an actionable no-results message. TV search names its scope and displays a focusable no-results row after an empty completed query. Existing search routes and paging remain in place. Source review confirmed the query-retention, labeled clear action, empty-state messaging, and separate TV handling. On Android APK workflow run #48 (attempt 2), free and Play bundled debug packaging passed; the emulator UI job failed before Junebug launched, so no search interaction was exercised. Query clearing, restored library state, return navigation, and TV focus still need runtime verification.

### P1-02 — Library setup and indexing experience

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Clarify empty-library setup, indexing progress/completion, storage problems, folder selection, retry/rescan, and failure feedback using existing indexing and storage mechanisms.
**Acceptance criteria:** Users can distinguish an empty library, indexing, and unavailable storage; setup and recovery actions are clear; progress/failure is useful where supported; existing scanner and storage mechanisms are reused without adding a duplicate scanner.
**Dependencies/blockers:** Trace current indexing, pending-operation monitoring, mobile/TV folder pickers, and storage providers.
**Audit and implementation evidence:** Mobile distinguishes active indexing, completed empty results, and terminal indexing failure, with folder recovery on failure. TV exposes active and failed indexing status alongside rescan and folder selection. SAF listing errors and invalid tree/document-listing responses now propagate into the existing worker retry/failure path instead of appearing as empty folders. Source review confirmed cancellation is rethrown, and `JunebugLibrary` only cleans up stale entries after a full scan succeeds. On Android APK workflow run #48 (attempt 2), free and Play bundled debug packaging passed; the emulator UI job failed before Junebug launched, so indexing and storage recovery were not exercised. Successful scans, retry exhaustion/terminal failure, revoked permissions, and partial-scan recovery still need runtime verification.

### P1-03 — Game context menu improvements

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Improve discoverability, organization, labels, icons, feedback, and parity of existing favorite, rename, custom-cover, and other game actions. Keep TV remote navigation accessible.
**Acceptance criteria:** Common existing actions are easy to locate and behave consistently; existing handlers/managers are reused; mobile and TV action parity and remote navigation are reviewed.
**Dependencies/blockers:** Review mobile context actions, shared interactor, TV game presenter/menu, and existing handlers.
**Audit and implementation evidence:** Mobile retains launch/restart, favorite, shortcut, custom name, and artwork actions, with replacement available alongside removal. TV context menus now expose favorite, rename/remove name, and add/replace/remove artwork through existing managers; database and cover operations report outcomes. Source review confirmed the mobile actions remain and TV actions use the existing managers with operation feedback. On Android APK workflow run #48 (attempt 2), free and Play bundled debug packaging passed; the emulator UI job failed before Junebug launched, so no menu action was exercised. D-pad access, focus restoration, and action outcomes still need runtime verification on mobile and TV.

### P1-04 — Custom cover experience

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Make the selected custom cover apparent, improve success/failure feedback and replacement/reset clarity, and check caching and presentation across cards, lists, and TV.
**Acceptance criteria:** Covers display consistently; users can tell a custom cover is selected and can replace or reset it clearly; success and failure leave understandable UI state; persistence and storage behavior remain intact across supported presentations.
**Dependencies/blockers:** Reuse the current custom-cover manager and database field; inspect image loading/refresh behavior on mobile and TV.
**Audit and implementation evidence:** Mobile can add, replace, and remove custom covers; the incorrect persistable-grant attempt on the `GetContent` result was removed because the existing manager copies the selected image. TV uses `OpenDocument` and the same manager. Cover changes now report success or failure. Source review confirmed mobile `GetContent` results are copied by the existing manager, TV uses `OpenDocument`, and cancellation does not invoke the update handler. On Android APK workflow run #48 (attempt 2), free and Play bundled debug packaging passed; the emulator UI job failed before Junebug launched, so picker flows were not exercised. Replace, cancel, remove, feedback, and presentation refresh/persistence still need runtime verification on mobile and TV.

### P1-05 — Game launch error recovery

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Improve messages and next steps for typed launch/compatibility errors, especially missing BIOS and unavailable or incompatible cores, while retaining diagnostics.
**Acceptance criteria:** Errors distinguish recoverable setup issues from serious failures, explain the issue and relevant next step, link to settings where supported, retain diagnostics, and preserve launch behavior unless a focused change is needed.
**Dependencies/blockers:** Trace `GameLoaderError`, launch handling, BIOS/core settings, and mobile/TV presentation.
**Audit and implementation evidence:** Source review confirmed that `GameLoader` checks BIOS files in the system directory and that missing-BIOS guidance points there in the base resource and translations that define the message. Existing typed launch errors and diagnostic reporting remain distinct, so other failures are not mapped to missing BIOS. On Android APK workflow run #48 (attempt 2), free and Play bundled debug packaging passed; the emulator UI job failed before Junebug launched, so launch error paths were not exercised. Missing-BIOS and other launch failures still need runtime verification; settings deep-link remediation is not implemented.

### P1-06 — Save-state user experience

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Clarify save-state slots and previews, distinguish save from load, communicate overwrite implications, and improve completion/failure feedback on mobile and TV.
**Acceptance criteria:** Slot identity and preview are understandable; save/load actions are distinct; overwrite risk is clear; successful and failed operations provide reliable feedback; storage and management behavior remain intact on both platforms.
**Dependencies/blockers:** Reuse existing state managers and inspect operation handlers and both game-menu UIs.
**Audit and implementation evidence:** The mobile slot screen distinguishes save from load, labels existing previews for accessibility, and warns when saving will replace a populated slot. Save/load operations now give explicit success and failure feedback, including empty/unavailable slots. The TV save preference summary warns about replacement. Source review confirmed distinct save/load actions, overwrite warnings, preview accessibility descriptions, and result-based operation feedback. On Android APK workflow run #48 (attempt 2), free and Play bundled debug packaging passed; the emulator UI job failed before Junebug launched, so save-state operations were not exercised. Save/load success, overwrite, cancellation, and failure behavior still need runtime verification on mobile and TV.

## Phase 2 — Visual Polish and Quality of Life

**Objective:** Refine Junebug's existing design and platform behavior without replacing its identity.

### P2-01 — Android TV navigation and focus

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Review D-pad focus order and states, screen transitions, contextual actions, back behavior, input configuration, and consistency with mobile functionality.
**Acceptance criteria:** TV flows are discoverable and usable by remote/controller; focused and selected states are clear; navigation/back behavior is coherent; TV-specific interaction remains deliberate.
**Dependencies/blockers:** Review existing Leanback fragments, presenters, preferences, and controller/input flows.
**Audit and implementation evidence:** TV browse, game, favorites, system, settings, and input flows use dedicated Leanback fragments, presenters, and focusable controls. Source review traced navigation and action paths; Android APK workflow run #51 passed free and Play package compilation. No runtime D-pad, focus-restoration, or back-navigation validation was available, so Android TV interaction remains unverified.

### P2-02 — Storage and SAF recovery

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Improve recovery when persisted folder access is revoked or storage becomes unavailable, and clarify folder-picker and permission outcomes.
**Acceptance criteria:** Storage failure is distinguishable from an empty directory; recovery routes are clear; SAF grants and existing library/game-loading behavior are preserved; external storage loss is handled safely.
**Dependencies/blockers:** Build on existing storage providers, persisted URI grants, folder pickers, and indexing; avoid introducing another storage path.
**Audit and implementation evidence:** Existing SAF and local providers propagate missing document-tree access and listing failures; indexing surfaces failure/retry states and does not clean up library entries after a failed scan. Mobile and TV retain their existing folder-picking and recovery routes. Android APK workflow run #51 passed free and Play package compilation. Revoked-grant and external-storage-loss behavior has not been exercised at runtime.

### P2-03 — Save synchronization presentation

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Clarify sync availability by edition, configuration/enabled state, recent outcomes where available, and error/conflict messaging.
**Acceptance criteria:** Users can tell whether sync is supported, configured, and enabled; recent outcomes and failures/conflicts are useful where data exists; no-op/free and Play behavior remain accurate.
**Dependencies/blockers:** Reuse shared save-sync abstraction and review both flavor implementations plus mobile and TV settings.
**Audit and implementation evidence:** Mobile and TV settings now distinguish unsupported sync, configuration, active work, and recorded failure using the existing free/Play implementations. Worker failures are retained for presentation and eligible for retry; Play sync no longer reports a missing Drive client or per-file errors as success, and downloads stage to a sibling temporary file before replacing local data. Android APK workflow run #51 passed free and Play package compilation. Account changes, sync success/failure/conflict, retry, and local-save preservation still need runtime validation.

### P2-04 — Game library organization

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Review sorting, viewing modes, property filters, favorites, missing artwork, system browsing, and large-library navigation.
**Acceptance criteria:** Useful organization controls are clear and work across applicable screens; existing database/query functionality is reused; large collections remain navigable.
**Dependencies/blockers:** Audit existing DAOs, routes, and mobile/TV browsing before proposing query or schema changes.
**Audit and implementation evidence:** The mobile game list supports title/recent-play sorting, list/grid modes, favorites/missing-artwork filters, and filtered empty/error recovery states. Paging append loading now retains loaded games and shows a footer spinner; append failures show an inline message and accessible Retry action in both list and grid, invoking Paging 3 retry. Grid footer spans all columns. Android APK workflow run #53 passed free and Play package compilation and ABI validation after this follow-up. Append loading/failure/retry and large-library behavior remain in the final runtime verification backlog.

### P2-05 — Metadata and artwork management

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Investigate targeted metadata refresh, artwork retrieval failure/retry, caching, and consistency.
**Acceptance criteria:** Existing retrieval paths are reused; retry/failure behavior is clear; refresh is targeted where supported; artwork and metadata remain consistent without a second retrieval pipeline.
**Dependencies/blockers:** First map current metadata providers, artwork storage, and cache behavior; do not introduce a parallel pipeline.
**Audit and implementation evidence:** Existing metadata indexing and Coil artwork loading remain the retrieval paths. The five-minute interceptor was removed because expiry did not schedule a new request and repeated requests during the cooldown were suppressed. Coil's existing cache/request policy now handles subsequent explicit or naturally reissued requests; an image already showing fallback is not automatically retried. No targeted metadata refresh API exists, so refresh remains limited by existing library indexing. Android APK workflow run #53 passed free and Play package compilation. Artwork failure/re-request behavior remains in the final runtime verification backlog.

### P2-06 — Application-wide visual consistency

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Review cards, covers, typography, spacing, icons, contrast, controls, dialogs, menus, loading/empty/error states, and transitions across mobile and TV.
**Acceptance criteria:** Focused changes preserve Junebug's visual identity, improve measured inconsistencies, and respect platform interaction/accessibility needs.
**Dependencies/blockers:** Use existing shared components and theme; treat `ui-reference-assets/` as visual references only.
**Audit and implementation evidence:** Shared Compose cards, text, and favorites screens now use semantic Material color roles consistent with the existing Junebug palette, reducing hard-coded color use without changing the established visual direction. Existing Leanback styling remains the TV presentation. Android APK workflow run #51 passed free and Play package compilation. Visual, contrast, scaling, and TV presentation checks remain unverified.

## Phase 3 — New Features and Frontend Enhancements

**Objective:** Add useful capabilities that fit existing architecture and can be reviewed independently.

### P3-01 — Recently played games

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Record last-played activity and show/relaunch recently played games on mobile and Android TV.
**Acceptance criteria:** Last-played activity is recorded reliably; recent games are ordered and relaunchable; mobile and TV presentations use existing game data where sufficient; no unnecessary database change is introduced.
**Dependencies/blockers:** Existing `lastPlayedAt` data and game DAO queries are present. Confirm behavior through authorized validation before marking verified.
**Audit evidence:** Successful game completion updates `lastPlayedAt`; DAO recent queries and home recent sections exist for mobile and TV. Android APK workflow run #51 passed package compilation, but recency ordering and relaunch remain in the final runtime verification backlog.

### P3-02 — Dedicated game information view

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Explore a richer game information screen with title, system, cover, available metadata, favorite state, management actions, and launch action.
**Acceptance criteria:** The view presents only information available from current metadata sources; relevant management and launch actions are accessible; mobile and TV experiences are considered.
**Dependencies/blockers:** Audit metadata availability and existing navigation/context actions before defining scope; avoid inventing data or duplicating actions.
**Audit and implementation evidence:** Mobile game context actions open a dedicated information route showing stored title, system, developer when present, source filename, last-played timestamp when present, and current cover through the existing image loader. The view reuses existing play and favorite actions and provides loading, missing-record, and retryable load-error states. Android TV's existing game context menu opens a metadata summary dialog while keeping its current actions. No new metadata source or persistence was added. Android APK workflow run #53 passed free and Play package compilation; navigation and presentation remain unverified at runtime.

### P3-03 — Library health overview

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Consider an optional overview of indexed game count, represented systems, missing artwork, games requiring attention, and metadata issues.
**Acceptance criteria:** Counts and issue indicators use existing library data; no unnecessary background processing is added; mobile and TV suitability is assessed.
**Dependencies/blockers:** Establish which signals are already queryable before proposing database or background work.
**Audit and implementation evidence:** A reactive Room aggregate reports indexed game count, distinct represented systems, and records without either a custom or metadata cover. It updates from existing games-table invalidation without a new scan or schema change. The screen is linked from mobile Systems and remains available when the library is empty. TV suitability was reviewed; no separate dashboard was added because the compact library summary complements existing TV system and recent/favorite collections. Counts reflect stored artwork URIs, not file reachability, and broader metadata issues are not currently tracked. Android APK workflow run #53 passed free and Play package compilation; runtime count accuracy and navigation remain unverified.

### P3-04 — System readiness information

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Investigate a pre-launch view of available cores, required BIOS, supported formats, and configuration warnings.
**Acceptance criteria:** Readiness uses existing core/BIOS detection; warnings are accurate and actionable; the view does not duplicate detection or promise unsupported compatibility.
**Dependencies/blockers:** Build on existing core selection, system configuration, and BIOS detection; review launch errors and mobile/TV affordances.
**Audit and implementation evidence:** The mobile game information view adds a per-game pre-launch summary using the selected `SystemCoreConfig`, existing supported extensions, and `BiosManager.getMissingBiosFiles` for the current game (including regional BIOS matching). It links to BIOS and core settings when relevant and explicitly states core installation/device compatibility are checked at launch rather than promising readiness. Android TV exposes the same system information in the existing game settings menu; that menu is reached in-game, so only mobile has a pre-launch route. Android APK workflow run #53 passed free and Play package compilation; runtime state and focus checks remain unverified.

### P3-05 — External emulator integration

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Review supported external emulator targets, intent construction, failure handling, return-to-Junebug behavior, and user-facing compatibility information.
**Acceptance criteria:** Supported targets and limitations are described accurately; failures and return behavior are handled clearly; no universal third-party compatibility is promised.
**Dependencies/blockers:** Trace existing external launcher and game completion handling before changing intents or lifecycle behavior.
**Audit and implementation evidence:** `ExternalGameLauncherActivity` handles Junebug's own `junebug://<appId>/play-game/id/...` shortcut, not third-party emulator integration; no supported third-party target or intent protocol is configured. Its launch failure path displays an error and finishes back to Junebug. The in-app Help now states the built-in-core/shortcut limitation. No package-name assumptions or changes to normal launch behavior were introduced. Android APK workflow run #53 passed free and Play package compilation. User-facing Help and shortcut/error return behavior remain unverified at runtime.

## Phase 4 — Major Functionality and Longer-Term Development

**Objective:** Plan substantial projects separately and protect existing data and compatibility.

### P4-01 — Portable save backup and restore

**Status:** IMPLEMENTED — NOT VERIFIED
**Description:** Plan a portable ZIP backup/import workflow for saves and states, with manifest/game identification, validation, staged restore, conflict resolution, and safe failure recovery. This is separate from cloud sync.
**Acceptance criteria:** Archives are validated before restore; restoration is staged and recoverable; conflicts require user-controlled resolution; valuable progress is never silently overwritten; mobile and TV workflows are considered.
**Dependencies/blockers:** Requires a defined archive format and data-integrity design; inspect current save/state managers and storage abstraction first.
**Implementation and validation evidence:** Added a version-1 ZIP format with a Junebug manifest, system and ROM filename identity, save/state type, core identity, relative archive entry, size, and SHA-256. It includes `.srm` files, supported state slots/autosaves, and their metadata sidecars; it excludes ROMs, BIOS, app settings, and credentials. Import validates ZIP structure, archive and entry bounds, manifest, checksums, path and destination names, unique game mapping, and sidecar pairing before staging. Existing conflicts are listed and users select replacements individually; unchecked files are kept. Restore stages all entries and originals before replacement, uses sibling temporary files, attempts rollback on failure, retains a recovery journal if rollback fails, and exposes a retry action in mobile and TV settings. Both platforms use SAF document pickers and the same engine. Focused unit tests cover export/restore, conflict preservation and replacement, checksum mismatch, unsupported format version, traversal path rejection, ambiguous game mapping, and a game/name mismatch. Cloud validation passed in [Android APK run #50714374200](https://github.com/dizzyvy/Junebug/actions/runs/50714374200): shared backup unit tests, free bundled APK compilation, ABI APK validation, all five ABI/universal artifact uploads, and Play bundled debug package compilation. Source and platform interaction remain unverified; provider and interrupted-operation tests are in the runtime backlog. Identity is `(systemId, fileName)`; ambiguous matches fail safely.

### P4-03 — Broader emulator support

**Status:** IN PROGRESS
**Description:** Continue improving supported systems, core availability/compatibility, BIOS requirements, file formats, metadata accuracy, and launch reliability.
**Acceptance criteria:** Each support claim is accurate for its system/core/version/ABI and relevant BIOS/formats; compatibility and gameplay reliability take priority over advertised system count.
**Dependencies/blockers:** Trace system/core configuration, delivery, native artifacts, and user-facing setup; preserve runtime identifiers.
**Audit evidence:** Existing system/core configuration, BIOS checks, and core delivery paths are present. This ongoing area requires specific follow-up items and evidence.
**Phase 4 audit evidence:** Added `docs/core-abi-availability.md`, sourced from all 20 `CoreID` filenames and bundled native targets. Citra has a nonempty bundled target only for arm64-v8a; PPSSPP has targets for arm64-v8a, armeabi-v7a, and x86, but not x86_64. `GameLoader` and system configurations already gate 3DS to arm64-v8a and PSP to those three available ABIs; no source mapping correction was supported. Android APK run #50714374200 also passed build-time ABI validation and uploaded the four ABI artifacts plus the universal artifact. The inventory and APK checks record packaged file presence, not gameplay compatibility. A full system, BIOS, format, and runtime compatibility review remains in progress.

### P4-04 — Netplay

**Status:** BLOCKED
**Description:** Establish feasibility, supported cores, networking requirements, limitations, and user experience before proposing implementation.
**Acceptance criteria:** A technical approach identifies runtime/core support and compatibility limits; no implementation begins before feasibility is established.
**Dependencies/blockers:** Blocked on technical feasibility with the current emulator runtime and cores. No supported approach was established in the source audit.
**Feasibility evidence:** As of 2026-12-21, Junebug pins LibretroDroid 0.14.0 (`buildSrc/src/main/java/deps.kt`). Its tagged [`GLRetroView.kt`](https://github.com/Swordfish90/LibretroDroid/blob/0.14.0/libretrodroid/src/main/java/com/swordfish/libretrodroid/GLRetroView.kt) exposes core/game loading, input, and serialization, but no session, peer transport, frame interception, synchronization, or rollback API. Tagged [`libretrodroid.cpp`](https://github.com/Swordfish90/LibretroDroid/blob/0.14.0/libretrodroid/src/main/cpp/libretrodroid.cpp) does not provide frontend netplay/session hooks. The [Libretro netplay protocol documentation](https://docs.libretro.com/development/retroarch/netplay/) describes frontend-managed TCP input exchange, canonical frame coordination, matching content/core, and deterministic behavior; those capabilities are not supplied by libretro cores alone. Junebug's serialization support is insufficient without per-frame coordination. Netplay would require a different supported frontend runtime or maintained LibretroDroid fork plus per-core compatibility, network/security, and mobile/TV session design. No speculative implementation was added; P4-04 remains BLOCKED.

## Sequencing and dependencies

Recommended order is Phase 1, then Phase 2, then Phase 3, then Phase 4. This is guidance rather than a rule that every task must finish before another starts. Resolve dependencies and regression risk explicitly:

1. Prioritize Phase 1 usability and recovery gaps, starting with search, then library setup/indexing and game actions; custom covers, launch recovery, and save-state work can follow as independently scoped tasks.
2. Phase 2 should reuse the established behavior and shared storage, save, query, theme, and platform implementations. Audit mobile and TV separately where interaction differs.
3. Recently played builds on existing game timestamps and queries. Game information, health overview, and system readiness depend on confirming available metadata and existing domain signals before designing new persistence or background work.
4. Portable restore requires data-integrity and conflict design. Netplay requires runtime/core feasibility research before any implementation is considered. These projects must not disrupt smaller improvements without a deliberate prioritization decision.

## Newly discovered work

Add newly discovered tasks here as concise entries with an identifier, description, status, acceptance criteria, and dependencies/blockers. Do not silently expand an existing task; keep related follow-up work separate and assign the next available `DISC-##` identifier. No additional tasks have been recorded yet.

## Final runtime verification backlog

Run this campaign after Phase 4; this list is planned validation, not completed evidence.

- Mobile library paging: append loading, append failure while preserving loaded rows, retry and append ordering in list and grid.
- Artwork: remote failure, Coil cache behavior, later request/recovery, and custom-cover preservation.
- Recently played: timestamp update, ordering, and relaunch on mobile and TV.
- Game information: route from game context, available metadata, cover, favorite/launch actions, missing game and retryable load error on mobile; TV context summary and D-pad operation.
- Library health: live counts after add/remove/favorite/cover changes, empty-library access, and scope labels on mobile; confirm TV suitability.
- System readiness: per-game selected core, supported formats, regional BIOS status, settings links, and launch-time compatibility check on mobile and TV.
- External launch boundary: Junebug shortcut success, launch failure dialog/return, and confirmation that Help does not imply third-party emulator support.
- Android TV D-pad navigation, selected/focused states, focus restoration, and back behavior.
- SAF permission revocation and storage recovery; save-sync success, failure, retry, conflict, and preservation of local saves.
- Portable backup export and archive validation using local and cloud SAF providers; cancellation and incomplete export handling.
- Restore conflict choices, kept and replaced files, missing or ambiguous games, corrupt archives, and storage exhaustion.
- Interrupted restore rollback, recovery journal discovery/retry, and protection of saves changed while restore is staged.
- Android TV remote navigation and focus across backup/import pickers, conflict choices, progress, cancellation, and recovery.
- Core availability and launch behavior across all four packaged ABIs, including the documented Citra and PPSSPP ABI exclusions; BIOS and supported-format checks.
- Netplay remains blocked unless new version-specific runtime/core evidence establishes a supported approach.
- Recheck changed mobile and TV UI at supported text scales and accessibility services.

## Change history

- **2026-12-21** — Removed RetroAchievements from Junebug's development goal and Phase 4 roadmap. P4-03 and P4-04 identifiers were preserved; the roadmap now tracks 20 tasks. RetroAchievements is excluded from implementation and final verification scope.
- **2026-12-21** — Implemented the portable save/state archive engine and mobile/TV SAF flows; added focused archive tests and wired them into the cloud Android APK workflow. The first run exposed and a follow-up fixed two Kotlin compiler errors. Android APK workflow run #50714374200 then passed the shared backup unit tests, free bundled debug APK compilation, ABI validation and all five ABI/universal artifact uploads, and Play bundled debug package compilation. Added a source-based bundled core/ABI inventory. Version-specific LibretroDroid 0.14.0 evidence confirms netplay remains blocked. Runtime SAF, restore recovery, mobile/TV interaction, BIOS, formats, and gameplay compatibility remain unverified; no task is marked VERIFIED and the comprehensive runtime campaign remains deferred.
- **2026-12-21** — Completed the two Phase 2 follow-ups and implemented Phase 3 information, health, readiness, and external-integration boundary work. `git diff --check`, parsing 155 resource XML files, workflow YAML parsing, and roadmap status recount passed. Android APK workflow run #53 passed free bundled debug compilation, ABI validation, all five ABI/universal artifact uploads, and Play bundled debug package compilation. Run #52 exposed an invalid Android string escape; the string was corrected and run #53 passed. No runtime tests were run; no Phase 1/2/3 task is marked VERIFIED. Added the post-Phase-4 runtime verification backlog.
- **2026-12-21** — Completed Phase 2 implementation and source review across TV/storage audits, save-sync status and failure handling, mobile library sorting/filtering/view modes, artwork failure cooldown, and shared visual tokens. `git diff --check` and parsing 155 Android resource XML files passed. Android APK workflow run #51 passed free bundled debug compilation, ABI validation, all five ABI/universal artifact uploads, and Play bundled debug package compilation. Run #50 exposed and a follow-up fixed two Compose import errors. Runtime UI, Android TV interaction, and sync/storage behavior still need validation; all six tasks remain IMPLEMENTED — NOT VERIFIED.
- **2026-12-20** — Phase 1 final verification review: source inspection covered all six tasks; `git diff --check` and resource XML parsing passed. GitHub Actions Android APK run #48 (attempt 2) passed free bundled debug APK assembly and ABI artifact upload, and passed Play bundled debug packaging. The Pixel emulator UI job failed before app startup on both attempts: HOME launched `com.google.android.googlesdksetup/.DefaultActivity`, and the script timed out waiting for Pixel Launcher to resume. The screenshot workflow therefore supplied no feature runtime evidence. All six Phase 1 tasks remain IMPLEMENTED — NOT VERIFIED; manual mobile and TV interaction checks are still required.
- **2026-12-20** — Created the tracked roadmap from the user-provided four-phase development and product improvement plan. Added task identifiers and statuses based on the repository source audit; no task was marked VERIFIED because this work did not run feature validation.
