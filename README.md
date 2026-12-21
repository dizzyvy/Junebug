<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/junebug-logo.svg">
    <img src="docs/assets/junebug-logo-light.svg" alt="Junebug" width="372" />
  </picture>
</p>

<p align="center"><strong>Your retro library, everywhere you play.</strong></p>

<p align="center">
  <a href="https://github.com/dizzyvy/Junebug/actions/workflows/android-apk.yml"><img alt="Android APK workflow" src="https://github.com/dizzyvy/Junebug/actions/workflows/android-apk.yml/badge.svg?branch=main"></a>
  <a href="https://github.com/dizzyvy/Junebug/actions/workflows/checkstyle.yml"><img alt="Checkstyle workflow" src="https://github.com/dizzyvy/Junebug/actions/workflows/checkstyle.yml/badge.svg?branch=main"></a>
  <a href="https://github.com/dizzyvy/Junebug/pulls"><img alt="Pull requests welcome" src="https://img.shields.io/badge/contributions-welcome-DEF67C?labelColor=182235"></a>
</p>

Junebug is an Android emulator frontend built on Libretro for phones, tablets, and Android TV. Keep a retro library organized, pick up games across supported systems, and play with touch controls or a controller.

## Features

- Automatically scan and organize a game library.
- Save and resume games with save states and save RAM.
- Play with controller support and configurable touch input.
- Sync saves with Google Drive in the Play edition.
- Update cores in the app or use bundled cores in the free edition.
- Use the mobile interface on phones and tablets, or the remote-friendly Android TV interface.

## Screenshots

<!-- Replace this placeholder with non-commercial Junebug UI screenshots. -->
<p align="center">
  <img src="docs/assets/screenshots-placeholder.svg" alt="Junebug app screenshot placeholder" width="780" />
</p>

## Supported systems

Atari 2600, Atari 7800, Atari Lynx, NES, SNES, Game Boy, Game Boy Color, Game Boy Advance, Sega Genesis, Sega CD, Sega Master System, Game Gear, Nintendo 64, PlayStation, PSP, arcade (FinalBurn Neo), Nintendo DS, PC Engine, Neo Geo Pocket, WonderSwan, and Nintendo 3DS.

## Download

Download the latest stable version from [GitHub Releases](https://github.com/dizzyvy/Junebug/releases/latest). Choose the universal APK for broad compatibility or the APK matching your device's processor architecture. Verify downloads with the attached `SHA256SUMS` file.

## Build

Android builds must run through GitHub Actions; do not build or package Junebug locally. The `Android APK` workflow builds the `freeBundleDebug` variant, which includes bundled emulator cores and the free app extensions. It runs for pushes and pull requests targeting `main`, and can also be started manually from the Actions tab.

The workflow uploads ABI-specific APK artifacts and the universal APK as `junebug-android-apk-universal`. Install the universal APK for broad device compatibility; install a matching ABI-specific artifact for a smaller download. Artifacts are retained for 14 days and are available from the successful workflow run’s **Artifacts** section.

Bundled native file availability by ABI is documented in [the core ABI inventory](docs/core-abi-availability.md). File presence is not a claim of gameplay compatibility.

For stable signing across CI runs, add the repository secret `JUNEBUG_DEBUG_KEYSTORE_B64` with the base64-encoded debug keystore. Without it, GitHub Actions uses its default debug keystore. Release signing is enabled only when all four release secrets are set: `JUNEBUG_RELEASE_KEYSTORE_B64`, `JUNEBUG_RELEASE_STORE_PASSWORD`, `JUNEBUG_RELEASE_KEY_ALIAS`, and `JUNEBUG_RELEASE_KEY_PASSWORD`. Never commit keystores or passwords. See [AGENTS.md](AGENTS.md) for the mandatory cloud-only build policy and CI details.

## Licensing and upstream credits

Junebug and its included source components retain their original licenses and applicable copyright notices. See [COPYING](COPYING) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Junebug uses LibretroDroid and emulator core projects as technical dependencies. Their upstream licenses and notices are retained with their respective sources and dependency metadata.
