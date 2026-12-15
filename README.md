# Junebug

Junebug is an Android emulator frontend built on Libretro. It supports phones, tablets, and Android TV, with automatic game library scanning, save states, controller and touch input, cloud save sync, and downloadable emulator cores.

## Supported systems

Atari 2600, Atari 7800, Atari Lynx, NES, SNES, Game Boy, Game Boy Color, Game Boy Advance, Sega Genesis, Sega CD, Sega Master System, Game Gear, Nintendo 64, PlayStation, PSP, arcade (FinalBurn Neo), Nintendo DS, PC Engine, Neo Geo Pocket, WonderSwan, and Nintendo 3DS.

## Build

Android builds must run through GitHub Actions; do not build or package Junebug locally. The `Android APK` workflow builds the `freeBundleDebug` variant, which includes bundled emulator cores and the free app extensions. It runs for pushes and pull requests targeting `main`, and can also be started manually from the Actions tab.

The workflow uploads `junebug-android-apk` from `junebug-app/build/outputs/apk/freeBundle/debug/junebug-app-free-bundle-debug.apk` and retains the artifact for 14 days. Download it from the successful workflow run’s **Artifacts** section. See [AGENTS.md](AGENTS.md) for the mandatory cloud-only build policy and CI details.

## Licensing and upstream credits

Junebug and its included source components retain their original licenses and applicable copyright notices. See [COPYING](COPYING) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Junebug uses LibretroDroid and emulator core projects as technical dependencies. Their upstream licenses and notices are retained with their respective sources and dependency metadata.
