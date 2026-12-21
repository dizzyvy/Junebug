# Emulator compatibility inventory

This inventory records what Junebug source configuration and the current checkout establish. It distinguishes system/core configuration, files in the source tree, APK packaging, runtime gates, and actual emulator behavior. A registered mapping or nonempty `.so` does **not** establish successful loading or gameplay compatibility. No device gameplay claims are made here.

## Registered systems and configured content extensions

The IDs, ordered core configurations, `uniqueExtensions`, and `supportedExtensions` below come from `GameSystem.SYSTEMS`. Extensions are written without a leading dot. Core names are the `CoreID` values; filenames and display names are in `CoreID.kt`.

| System ID | Configured core choice(s) | Unique extensions | Supported extensions |
| --- | --- | --- | --- |
| `atari2600` | `STELLA` | `a26` | `a26` |
| `nes` | `FCEUMM` | `nes` | `nes` |
| `snes` | `SNES9X` | `smc`, `sfc` | `smc`, `sfc` |
| `sms` | `GENESIS_PLUS_GX` | `sms` | `sms` |
| `md` | `GENESIS_PLUS_GX` | `gen`, `smd`, `md` | `gen`, `smd`, `md` |
| `scd` | `GENESIS_PLUS_GX` | — | `cue`, `iso`, `chd` |
| `gg` | `GENESIS_PLUS_GX` | `gg` | `gg` |
| `gb` | `GAMBATTE` | `gb` | `gb` |
| `gbc` | `GAMBATTE` | `gbc` | `gbc` |
| `gba` | `MGBA` | `gba` | `gba` |
| `n64` | `MUPEN64_PLUS_NEXT` | `n64`, `z64` | `n64`, `z64` |
| `psx` | `PCSX_REARMED` | — | `iso`, `pbp`, `chd`, `cue`, `m3u` |
| `psp` | `PPSSPP` | — | `iso`, `cso`, `pbp` |
| `fbneo` | `FBNEO` | — | `zip` |
| `mame2003plus` | `MAME2003PLUS` | — | `zip` |
| `nds` | `DESMUME`, `MELONDS` | `nds` | `nds` |
| `atari7800` | `PROSYSTEM` | `a78` | `bin` |
| `lynx` | `HANDY` | `lnx` | `lnx` |
| `pce` | `MEDNAFEN_PCE_FAST` | `pce` | `bin` |
| `ngp` | `MEDNAFEN_NGP` | `ngp` | `ngp` |
| `ngc` | `MEDNAFEN_NGP` | `ngc` | `ngc` |
| `ws` | `MEDNAFEN_WSWAN` | `ws` | `ws` |
| `wsc` | `MEDNAFEN_WSWAN` | `wsc` | `wsc` |
| `dos` | `DOSBOX_PURE` | `dosz` | `dosz` |
| `3ds` | `CITRA` | `3ds` | `3ds` |

There are 25 registered systems, 20 core IDs, and 26 system/core configurations because NDS has two selectable configs. `CoresSelection` defaults NDS to `MELONDS` unless the DeSmuME save migration is pending; the user can select a configured core. The other systems use the first configured core. `GameLoader` does not retry another core when the chosen core cannot be found or is ineligible: it returns a load-core or unsupported-architecture error.

The extension lists are discovery metadata, not binary/content validation. `LibretroDBMetadataProvider` uses database filename/CRC/serial matches, configured unique extensions, and, for selected systems, filenames or supported extensions under a matching system path. FBNeo and MAME2003Plus use path-plus-filename matching rather than ZIP extension detection, so `zip` alone does not route those systems. `.bin` is not a unique system identifier for Atari 7800 or PC Engine. The system table does not prove that every file with a listed extension is valid for the core, that every core accepts every listed extension, or that the content loads. `GameLoader` resolves the configured game files and passes them to the core; source code does not perform general ROM-format validation.

## Bundled native libraries

Core IDs and expected library filenames are defined by `CoreID.kt`. This is a source-tree inventory of nonempty targets under `junebug-cores/bundled-cores/src/main/jniLibs`; the symlink targets were checked in this checkout. It does **not** establish runtime loading or gameplay.

| Core ID | Expected library filename | arm64-v8a | armeabi-v7a | x86 | x86_64 |
| --- | --- | :---: | :---: | :---: | :---: |
| `STELLA` | `libstella_libretro_android.so` | Yes | Yes | Yes | Yes |
| `FCEUMM` | `libfceumm_libretro_android.so` | Yes | Yes | Yes | Yes |
| `SNES9X` | `libsnes9x_libretro_android.so` | Yes | Yes | Yes | Yes |
| `GENESIS_PLUS_GX` | `libgenesis_plus_gx_libretro_android.so` | Yes | Yes | Yes | Yes |
| `GAMBATTE` | `libgambatte_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MGBA` | `libmgba_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MUPEN64_PLUS_NEXT` | `libmupen64plus_next_gles3_libretro_android.so` | Yes | Yes | Yes | Yes |
| `PCSX_REARMED` | `libpcsx_rearmed_libretro_android.so` | Yes | Yes | Yes | Yes |
| `PPSSPP` | `libppsspp_libretro_android.so` | Yes | Yes | Yes | **No** |
| `FBNEO` | `libfbneo_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MAME2003PLUS` | `libmame2003_plus_libretro_android.so` | Yes | Yes | Yes | Yes |
| `DESMUME` | `libdesmume_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MELONDS` | `libmelonds_libretro_android.so` | Yes | Yes | Yes | Yes |
| `HANDY` | `libhandy_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MEDNAFEN_PCE_FAST` | `libmednafen_pce_fast_libretro_android.so` | Yes | Yes | Yes | Yes |
| `PROSYSTEM` | `libprosystem_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MEDNAFEN_NGP` | `libmednafen_ngp_libretro_android.so` | Yes | Yes | Yes | Yes |
| `MEDNAFEN_WSWAN` | `libmednafen_wswan_libretro_android.so` | Yes | Yes | Yes | Yes |
| `CITRA` | `libcitra_libretro_android.so` | Yes | **No** | **No** | **No** |
| `DOSBOX_PURE` | `libdosbox_pure_libretro_android.so` | Yes | Yes | Yes | Yes |

The missing targets are Citra for `armeabi-v7a`, `x86`, and `x86_64`, and PPSSPP for `x86_64`. Their symlink entries do not resolve to nonempty files in this checkout. The other 76 ABI/core targets resolve to nonempty files. These absences agree with the explicit system gates below; no missing target is evidence that a gated system is usable on another ABI.

## APK packaging and runtime gates

`junebug-app/build.gradle.kts` declares APK ABI splits for `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`, and a universal APK. The `bundle` flavor adds `:bundled-cores` as a dependency. Android APK workflow validation builds `freeBundleDebug`, checks packaged ELF class/machine data, and uploads those four split APKs plus the universal APK. Its separate Play job compiles `playBundleDebug` but does not establish dynamic-feature delivery. A universal APK packages the configured splits; it does not add a missing core/ABI target or promise that all systems work on every ABI.

When the task requests Play and Dynamic, `settings.gradle.kts` and `junebug-app/build.gradle.kts` conditionally include dynamic core feature modules. The free core updater source pins LemuroidCores tag `1.17.0`, builds a download URL using the current process ABI, and validates the downloaded ELF before installing it. This checkout and the Android APK workflow do not verify that every remote dynamic artifact exists, downloads, installs, or loads. Do not infer dynamic delivery success from bundled files or the bundle workflow.

`currentProcessAbi()` in `AndroidAbi.kt` uses process bitness and the first corresponding `Build.SUPPORTED_*_BIT_ABIS` entry. `GameLoader` checks explicit `supportedOnlyArchitectures` before loading, then searches the app native-library directory and app files for the configured filename and requires a valid ELF class, machine, and loadable segment for that process. The helper only recognizes `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`. It does not establish device-specific 32-bit process availability. PSP/PPSSPP is explicitly limited to `arm64-v8a`, `armeabi-v7a`, and `x86`; 3DS/Citra is limited to `arm64-v8a`. Other configured systems have no explicit `supportedOnlyArchitectures` gate, but still require a library matching the running process. If no matching file is found, `GameLoader` fails rather than choosing a different core or ABI.

## BIOS configuration and detection

Only these BIOS requirements are explicit in the `SystemCoreConfig` values:

| System/core | Configured requirement | Launch-time behavior |
| --- | --- | --- |
| Sega CD / `GENESIS_PLUS_GX` | Region maps: Europe → `bios_CD_E.bin`; Japan → `bios_CD_J.bin`; USA → `bios_CD_U.bin` | `BiosManager` extracts letter-only parenthesized labels from the game title. If one or more match configured regions it checks those files; if none match it checks all configured regional files. |
| Lynx / `HANDY` | `lynxboot.img` | Always included in missing-file checks. |

`GameLoader` rejects launch when `BiosManager.getMissingBiosFiles` finds any configured requirement absent in the system directory. That check uses file existence; it does not verify file contents or checksums at launch.

`BiosManager` also inventories these catalog filenames: PSX `scph101.bin`, `scph7001.bin`, `scph5501.bin`, `scph1001.bin`; Lynx `lynxboot.img`; Sega CD `bios_CD_E.bin`, `bios_CD_J.bin`, `bios_CD_U.bin`; and NDS `bios7.bin`, `bios9.bin`, `firmware.bin` (with `nds_firmware.bin` as the configured external-name alias). Import matches configured external CRC32 first and an external name only where one is configured, then copies to Junebug's internal filename. Presence in this catalog alone does not make a file required by the launch check. The source config does not establish whether a core has additional internal/default BIOS behavior.

## Limits and unknowns

- The source establishes configured system/core mappings, extension lists, explicit architecture gates, BIOS checks, and bundled file targets. It does not establish successful `dlopen`/core initialization, whether every advertised content extension is accepted, or actual gameplay compatibility, stability, or performance.
- Dynamic core delivery is coded against a versioned upstream URL and validates ELF files after download, but remote artifact availability for every core/ABI is not established by this repository audit.
- Runtime behavior on a physical device, 32-bit process availability on a given device, BIOS correctness, system/region edge cases, and representative games/formats remain unverified.
- The Android APK build proves the configured bundled build and package checks succeed for its artifacts. It does not validate the dynamic Play flavor, actual loading, or gameplay.
