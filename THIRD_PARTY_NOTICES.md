# Third party notices

Junebug retains the licenses and copyright notices included with its source and bundled dependencies. Do not remove those notices when redistributing the project.

## Application source

The application is based on the GPL-3.0-licensed Lemuroid project. The GPL text is in [COPYING](COPYING), and original source copyright headers remain in place.

## Bundled emulator cores

The emulator core source and native libraries are vendored under `junebug-cores/`. They were imported from the upstream LemuroidCores repository at revision `fee2e824525daa22bcf318f96127fe43fa8a15ad`. Core project names and native library names retain their upstream identifiers because the loader, dynamic feature modules, and downloaded core packages depend on them.

## External libraries

The Gradle dependency catalog in `buildSrc/src/main/java/deps.kt` lists the external Android and Libretro libraries used by Junebug. Their upstream licenses apply in addition to the application license. Runtime core and PPSSPP asset updates use the upstream LemuroidCores release source configured in the application.
