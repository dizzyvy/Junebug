# Bundled core ABI availability

This is a source-tree inventory of nonempty bundled native library targets under `junebug-cores/bundled-cores/src/main/jniLibs`. It records whether a file target is present for an ABI; it does **not** establish that a core loads, that a game works, or that a system is gameplay-compatible. The APK workflow separately validates packaged native libraries in cloud builds.

Core IDs and expected library filenames are defined by `CoreID.kt`. ABI-specific system restrictions are declared by `GameSystem.kt` and checked by `GameLoader`; the table does not override those restrictions.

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

The missing targets are Citra for `armeabi-v7a`, `x86`, and `x86_64`, and PPSSPP for `x86_64`. Their symlink entries do not resolve to nonempty files in this checkout. The other 76 ABI/core targets resolve to nonempty files.

System-level architecture gates further narrow availability: PSP's PPSSPP configuration allows `arm64-v8a`, `armeabi-v7a`, and `x86`; Nintendo 3DS's Citra configuration allows only `arm64-v8a`. Other systems may use different cores/configurations, so do not infer a system's support from this core-level table alone.

BIOS requirements and supported game formats are system/core configuration details, not properties of native file presence. Consult the specific `GameSystem` and `SystemCoreConfig` entries and `GameLoader` checks before making a claim. This inventory is not a compatibility matrix and makes no gameplay, performance, or universal-ABI claims.
