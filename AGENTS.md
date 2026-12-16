# Junebug development manual

These instructions apply to the whole repository and every future Codex session or coding agent. Read them before changing code. Keep this file aligned with the source and workflows when project configuration changes.

## Mandatory cloud-only Android build policy

**Junebug APKs and all Android application builds must run on GitHub Actions cloud runners. This rule is strict.**

Never run local Gradle or Android build commands; compile or package Junebug locally; generate APKs, AABs, or other Android installation packages locally; install or use a local Android SDK/build environment for this project; or substitute a local build when CI fails. This prohibition includes commands such as `./gradlew assemble...`, `./gradlew build`, `./gradlew test`, `./gradlew ktlintCheck`, Android Studio build actions, and equivalent tools. Do not try another local toolchain as a workaround.

Allowed local work includes source reading, editing, `rg` searches, Git inspection, and non-build static checks. If validation compiles, packages, or builds Android code, run it only through GitHub Actions. Before any commit or push, follow the authorization boundaries below; do not use a push merely to trigger CI without authorization.

The current APK workflow is `.github/workflows/android-apk.yml` (`Android APK`). It runs for pushes to `main`, pull requests targeting `main`, and manual `workflow_dispatch`. Its `Build bundled debug APKs` step runs `./gradlew --no-daemon --stacktrace assembleFreeBundleDebug` on `ubuntu-latest`, with Temurin JDK 17 and Android SDK setup. The Gradle heap is set to 4 GiB because packaging the bundled native cores exceeded the previous 2.5 GiB heap on GitHub Actions. The `junebug-app` module produces four ABI-specific APKs plus a universal APK. The workflow uploads them as `junebug-android-apk-arm64-v8a`, `junebug-android-apk-armeabi-v7a`, `junebug-android-apk-x86`, `junebug-android-apk-x86_64`, and `junebug-android-apk-universal`, each retained for 14 days. Install `junebug-android-apk-universal` for broad compatibility; use a matching ABI artifact for a smaller download. A separate `Verify Play bundled debug package` job runs `assemblePlayBundleDebug --stacktrace` so Play variant packaging is visible independently from KtLint and the downloadable free APKs. The `Pixel emulator UI screenshots` job builds the free bundled debug APK, enables KVM, launches a Pixel 7 Pro API 35 emulator, drives the mobile UI with adb, and uploads the five screen captures, six rasterized reference images, and side-by-side/difference comparisons in `junebug-ui-visual-verification`. Its disposable UI database fixtures are seeded only on the emulator. Screenshot comparison is optional manual verification available through workflow_dispatch; it is not required CI validation. These are debug APKs for review, not signed release deliverables.

Stable CI debug signing is optional and uses the repository secret `JUNEBUG_DEBUG_KEYSTORE_B64`, containing a base64-encoded debug keystore. When that secret is absent, Gradle uses the default debug keystore. Release signing is enabled only when all of these repository secrets are set: `JUNEBUG_RELEASE_KEYSTORE_B64`, `JUNEBUG_RELEASE_STORE_PASSWORD`, `JUNEBUG_RELEASE_KEY_ALIAS`, and `JUNEBUG_RELEASE_KEY_PASSWORD`. Keystore files are decoded only on cloud runners into the ignored `keystore/` directory. Never commit keystores or passwords.

To use the workflow, open the Junebug repository on GitHub, go to **Actions → Android APK**, select **Run workflow** for the appropriate branch, then open the run and inspect the `Build Junebug APK` job and its logs. On success, download the architecture-specific artifact for the target device or `junebug-android-apk-universal` for broad compatibility from the run's **Artifacts** section. Push and pull request runs appear in Actions automatically after authorized Git operations. If a run fails, inspect the first failing step and its log, distinguish checkout/toolchain/dependency-resolution/Gradle errors from artifact-upload errors, and fix the source or workflow before retrying in CI. Do not fall back to a local build.

Stable GitHub releases are published by `.github/workflows/android-release-apk.yml` (`GitHub Stable Release`) when a `vMAJOR.MINOR.PATCH` tag is pushed. The tag must match the app's `versionName`, and a corresponding `release-notes/<tag>.md` file must exist. The workflow requires all four release signing secrets, builds `assembleFreeBundleRelease` on a GitHub-hosted runner, verifies every APK signature and signing certificate, creates `SHA256SUMS`, and publishes a stable GitHub Release titled `Junebug <version>`. The release includes universal and ABI-specific APKs and the signing certificate fingerprint. Never commit keystores or passwords. This workflow publishes GitHub Releases; it does not publish to an app store.

`.github/workflows/checkstyle.yml` (`Checkstyle`) runs for pushes and pull requests targeting `main`; it has no manual trigger or inputs. It sets up JDK 17, Android SDK, and Gradle, then runs only `./gradlew ktlintCheck --continue` on the cloud runner. It does not compile or assemble Android variants and does not upload an APK artifact. APK assembly is handled independently by `.github/workflows/android-apk.yml` and `.github/workflows/android-release-apk.yml`. Use the Checkstyle logs for formatting failures, the Android APK logs for debug build failures, and the GitHub Stable Release logs for release build or signature verification failures.

## Project at a glance

Junebug is a Kotlin Android emulator frontend for phones, tablets, and Android TV. The app UI and orchestration are Kotlin; Android resources and manifests are XML; Gradle Kotlin DSL configures projects; bundled emulator cores include native libraries. The app uses Jetpack Compose for mobile screens, Android Leanback components for TV, Dagger for dependency injection, Room for the game library database, WorkManager and App Startup for background/startup work, and LibretroDroid to host libretro cores.

### Root modules

Gradle project inclusion is defined in `settings.gradle.kts`; dependency versions and Android SDK levels are centralized in `buildSrc/src/main/java/deps.kt`.

| Project | Responsibility |
| --- | --- |
| `junebug-app` | Android application, manifests, mobile Compose UI, game activities/service, Android TV UI, themes, application wiring, and application variants. |
| `junebug-app-shared` | Shared emulator/library domain code: game and system models, loading, core management, BIOS, storage, saves/states, Room database, and related abstractions. |
| `junebug-app-ext-free` | Free/open-source app implementations, including core update and save-sync extension points. |
| `junebug-app-ext-play` | Google Play implementations, including Play delivery and Drive save sync integrations. |
| `junebug-cores/bundled-cores` (`:bundled-cores`) | Bundled native core artifacts and their project wiring. |
| `junebug-cores/lemuroid_core_*` | Individual native/core feature projects, conditionally included for Play + Dynamic builds. Their project IDs and directory names retain upstream technical names; do not rename casually. |
| `junebug-metadata-libretro-db` | Libretro metadata database access. |
| `junebug-touchinput` | Touch control layouts and system-specific virtual controller configuration. |
| `junebug-util` | Shared utility code. |
| `baselineprofile` | Macrobenchmark/instrumentation baseline profile sources; this is not a general unit-test suite. |

Core project inclusion and `projectDir` mappings are intentionally conditional: `settings.gradle.kts` and `junebug-app/build.gradle.kts` include dynamic feature projects only when the requested task contains both `Play` and `Dynamic`. Bundled core files use symlinks into the core project sources; preserve those links and validate their targets with static filesystem inspection when changing core layout.

### App architecture and entry points

- `junebug-app/src/main/java/com/junebug/emulator/app/JunebugApplication.kt` is the Dagger application entry point. It attaches extension context, chooses a main-process or game-process App Startup initializer, applies Material Dynamic Colors, and configures image loading.
- `MainProcessInitializer` schedules library/core update and save-sync work; `GameProcessInitializer` acquires the game-process lock. The game process is distinct from the main process.
- `JunebugApplicationComponent.kt` and `JunebugApplicationModule.kt` define application dependency injection and providers. Follow those bindings when adding services or shared dependencies.
- Mobile navigation is under `junebug-app/src/main/java/com/junebug/emulator/app/mobile/feature/`. `feature/main/MainNavigationRoutes.kt` declares main routes (home, favorites, search, systems, game lists, and settings); screen and view-model pairs live with each feature. Game menu and settings navigation are separate feature areas.
- Android TV is implemented separately under `app/tv/` in the source tree (`junebug-app/src/main/java/com/junebug/emulator/app/tv/`) with activities, fragments, Leanback presenters/preferences, and TV-specific input flows. Keep TV behavior in view when editing shared app behavior.
- Themes and UI resources are in `junebug-app/src/main/res/`; localized strings are in `values*/strings.xml`. Keep all supported translations and both mobile/TV styling resources coherent when changing user-visible text or appearance.

### Emulator and game flow

`GameSystem`, `SystemID`, `CoreID`, and `SystemCoreConfig` in `junebug-app-shared/src/main/java/com/junebug/emulator/lib/library/` describe supported systems, their libretro core IDs, options, controllers, and file extensions. `GameLoader` at `junebug-app-shared/src/main/java/com/junebug/emulator/lib/game/GameLoader.kt` prepares a game by selecting/loading the core, checking ABI and BIOS requirements, resolving game files through the library/storage layer, loading save RAM and eligible autosave states, and assembling core variables/directories. Playback is hosted by `GameActivity`/`GameService` in the app module through the LibretroDroid dependency declared in `deps.kt`.

Touch controls are configured in `junebug-touchinput`; controller bindings and game input screens are in the app's mobile and TV feature areas. Core update behavior is abstracted in `junebug-app-shared/src/main/java/com/junebug/emulator/lib/core/CoreUpdater.kt`, with free and Play implementations in their respective extension modules. PPSSPP has special asset management via `CoreID`'s asset manager path. Preserve core IDs, expected native `.so` names, feature project IDs, and upstream update endpoints when modifying emulator integration: they are runtime/dependency identifiers even if they contain upstream naming.

The library and storage code uses Android document/storage abstractions, SAF-facing providers, and `DirectoriesManager`. Save RAM and save states are handled by `SavesManager`/`StatesManager` and related coherency/migration code. Save-sync is an abstraction with a no-op/free implementation and a Play/Drive implementation. BIOS requirements and files are managed by the BIOS domain code. Inspect the relevant interfaces and both flavor implementations before changing behavior.

Room database code is under `junebug-app-shared/src/main/java/com/junebug/emulator/lib/library/db/`. The current database class is `JunebugDatabase` (database name `junebug`, schema version 10); its existing non-destructive upgrade chain covers schema versions 7 through 10 and is in `db/dao/Migrations.kt` and `db/dao/GameSearchDao.kt`. Schema snapshots live in `junebug-app-shared/schemas/`, including historical package/database-name directories. Preserve historical snapshots and write/retain migrations when changing persisted schema; never rename or discard schema history as a branding cleanup.

## Android configuration and variants

- App ID and namespace are `com.junebug.emulator` in `junebug-app/build.gradle.kts`; debug adds `.debug` and uses a `Junebug Debug` label, while release uses `Junebug` with R8 minification and resource shrinking. Version code/name are in the app module build file.
- Flavor dimensions are `opensource` (`free`, `play`) and `cores` (`bundle`, `dynamic`). `freeBundleDebug` is the APK variant built by the current cloud APK workflow. Its ABI splits cover `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`, with a universal APK retained. `bundle` includes `:bundled-cores`; `dynamic` selects on-demand core handling. Play-only extension code supplies Play services/Drive functionality; free has its own extension implementations.
- Android SDK levels, dependency coordinates/versions, and plugin versions are in `buildSrc/src/main/java/deps.kt`; root plugin wiring is in `build.gradle.kts`. The Gradle wrapper version is in `gradle/wrapper/gradle-wrapper.properties`. Java/Kotlin target configuration is in the module Gradle files (the app targets JVM 17).
- `junebug-app/src/main/AndroidManifest.xml` and flavor/source-set manifests define application components, launchers, deep links, permissions, and device features. Inspect merged inputs statically in source; any merged-manifest/build validation must happen on GitHub Actions.
- App icons and adaptive icons are under `junebug-app/src/main/res/` (and app branding assets under `junebug-app/icon/`). Localized display labels and resource branding are managed in Android resource files.
- `gradle.properties` controls Gradle/Android build options. Do not alter build infrastructure just to bypass the cloud-only policy.

When adding a library, first search `deps.kt` and existing module declarations for an existing coordinate. Add or update its version/coordinate centrally and declare it only in the module that needs it. Keep Android plugin, Kotlin, Compose, and SDK compatibility aligned. Major dependencies or architectural changes require approval first.

## Practical development workflow

1. Read this file, then inspect the target module and neighboring implementations before editing. Use `rg --files <path>` to map a feature and `rg "Symbol|resource_name" <path>` to follow calls and resource usage.
2. Trace behavior across UI, view model, domain abstraction, and platform/variant implementation instead of adding app-wide logic to a screen. For emulator work, trace system/core configuration through `GameLoader`, core updater and extension implementation, native module wiring, and relevant touch/controller mapping.
3. For a mobile UI change, inspect the feature's screen, view model, navigation declarations, string resources, Compose theme, and any TV equivalent. Add routes to the existing route model and preserve back-stack/bottom-navigation behavior. For TV work, use the corresponding Leanback components and remote/controller navigation patterns.
4. For existing mobile UI, extend the current route, screen, and shared Compose
   components in place. Do not recreate or replace an existing screen from
   scratch. Before editing, name the current screen file and the reusable
   components you will use, then make the smallest scoped diff that addresses
   the request.

5. Treat files in `ui-reference-assets/` as visual references and regression
   targets only. Never import, parse, or generate app UI from them. They are
   not runtime or build inputs. Screenshot comparison is optional manual verification through the
   workflow_dispatch UI screenshot job; it is not required CI validation. When
   that manual workflow is run, compare the built screen against the reference
   and fix only the measured delta.

6. Do not replace a whole screen file when a focused change can achieve the
   result. If a new component is genuinely required, explain why the existing
   shared components cannot serve the need.
7. For Android configuration, inspect all relevant manifests, Gradle source sets/flavors, and `deps.kt`; avoid changing only one variant when a shared/flavor-specific counterpart exists.
8. For persistence changes, inspect Room entities, DAOs, database version, migrations, and schema snapshots together. For core/native changes, inspect symlinks and module wiring without invoking a build.
9. Make focused edits and update docs/resources in the same change when behavior or user-facing text changes. Preserve copyright headers, required licenses, and third-party attributions in `COPYING` and `THIRD_PARTY_NOTICES.md`.
10. Review statically: `git diff --check`, `git status --short`, focused `rg` searches, and direct inspection of changed files. Do not run Gradle validation locally. Run relevant CI through GitHub Actions when authorized and report the exact workflow/run result.
The repository currently has no conventional `src/test` or `src/androidTest` suite directories. `baselineprofile` contains startup macrobenchmark/instrumentation sources. Do not claim automated unit coverage that is not present. The `Checkstyle` workflow runs only `ktlintCheck` in CI; it is a cloud check, not permission to run that command locally. The `Android APK` workflow is the current end-to-end Android assembly check.

For failures, use the available CI logs and source/configuration to identify the failing stage. Check workflow setup/action versions, JDK/SDK setup, dependency resolution, Gradle configuration, native core symlink paths, variant selection, and artifact output path as appropriate. Never make a local build attempt to diagnose a CI build failure.

## Git, review, and documentation

- Inspect `git status --short` and diffs before and after edits. Do not overwrite user work or discard unrelated changes. Explain material changes and static checks in the handoff.
- Do not commit or push unless the user explicitly authorizes that operation. Ask before repository settings/secrets changes, removing existing functionality/data, major dependencies, or significant architecture changes. Do not commit credentials, signing keys, or other secrets.
- Keep `README.md`, `THIRD_PARTY_NOTICES.md`, `COPYING`, CI configuration, and this manual accurate. Upstream names that remain in native core project IDs, licenses, notices, historical schemas, or technical download/update URLs are intentional where code depends on them; remove only after confirming no compatibility or legal role.
- Add a nested `AGENTS.md` only where a module has genuinely distinct rules that cannot be represented clearly here; do not create redundant instruction files.

## Agent boundaries

### Always

- Follow the existing architecture and conventions, and inspect relevant code before changing it.
- Keep documentation and instructions accurate to the repository.
- Use GitHub Actions for every Android build, compile, package, APK, or AAB operation.
- Verify changes through appropriate CI workflows when authorized; report when cloud verification has not been run.
- Preserve user changes, runtime identifiers, schema history, and required license/copyright notices.

### Ask first

- Before adding a major dependency or making a significant architectural change.
- Before deleting existing functionality or persisted data.
- Before pushing changes when the user has not authorized a push; also obtain authorization before committing.
- Before changing repository settings, GitHub Actions secrets, or signing/release configuration.

### Never

- Build or compile the Android application locally, run local Gradle build/validation tasks, or generate APK/AAB/installable packages locally.
- Commit secrets, credentials, signing keys, or private keys.
- Make destructive changes without authorization.
- Invent architecture, commands, paths, workflow configuration, or validation results.
- Remove existing functionality merely to make an implementation easier.
- Treat a failed or unavailable GitHub Actions build as permission to build locally.
