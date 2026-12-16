---
name: cine-portrait-build
description: Set up, build, run and debug the Cine Portrait Android app (Kotlin + Jetpack Compose, Media3, Backdrop Liquid Glass). Use before scaffolding the project, building, installing on a device/emulator, or fixing Gradle/Android build errors.
---

# Cine Portrait — Build & Run

Read `../../AGENTS.md` and `../../ARCHITECTURE.md` first. Status:
concept/pre-build until the app module exists; do not claim commands
work until you have run them.

## Project shape (planned)

- Single Android app, Kotlin + Jetpack Compose.
- Package name: `app.cineportrait.player` (permanent once
  published; confirm availability in Play Console at first upload).
- `app/` module; packages per `ARCHITECTURE.md` (ui, player, reframe,
  library, subtitles, settings, data). Split into Gradle modules only
  when needed.
- All dependency versions in `gradle/libs.versions.toml` only:
  Compose BOM, Media3 (+ FFmpeg decoder extension), Backdrop
  (`io.github.kyant0:backdrop:<version>`, pinned), face-detection
  library. Check each library's minimum Android/Compose requirements
  against the low-end target before adding or upgrading.
- App bundles / ABI splits to keep the download small on low-end
  phones; compile in only needed FFmpeg decoders.

## Setup checklist

1. JDK and Android Studio versions: record the exact versions used in
   `README.md` when scaffolding; keep the Gradle wrapper committed.
2. `local.properties` (SDK path) stays out of version control
   (`.gitignore` covers it).
3. Signing keys/keystores never enter the repo; release signing is
   configured outside version control (see `../release/SKILL.md`).
4. Minimum Android version: decided 2026-12-16 in `DECISIONS.md` as
   minSdk 26 (Android 8.0), targetSdk 36, compileSdk 37.2.

## Commands (verify, then document)

Expected standard commands once scaffolded:

```bash
./gradlew assembleDebug
./gradlew installDebug
./gradlew test
./gradlew connectedAndroidTest
./gradlew bundleRelease   # release bundle, signing configured
```

Whoever scaffolds the project must run these, fix what fails, and
replace the planned commands in `README.md`/`AGENTS.md` with the
verified ones in the same change.

## Running on devices

- Emulator is fine for UI layout, glass ON/OFF, navigation and sheets.
- Playback, codec, reframe and performance behaviour require real
  devices: low-end (2–3 GB RAM), mid-range, flagship (`TESTING.md`).
  Emulator results never support performance or codec claims.
- Test media: only legal sample clips from `../../test-media/`.

## Common failure areas (check first)

- **Compose/library version skew:** Backdrop and Media3 pin Compose
  and Kotlin requirements; align via the version catalog, don't force
  versions ad hoc.
- **FFmpeg extension build:** native ABI issues and app size; confirm
  only needed decoders/ABIs are included; check LGPL obligations
  before release.
- **Scoped storage / media permissions:** behaviour differs by Android
  version; test on oldest and newest supported versions; import uses
  durable URI permissions for referenced files.
- **Surface lifecycle bugs:** black screen / sound-only after pause,
  PiP or rotation — see `../playback-reliability/SKILL.md` before
  patching symptoms.
- **Glass performance:** if glass stutters, optimise the surface
  (smaller area, simpler shadows) — never auto-disable glass; the
  Settings toggle is the only switch.

## Definition of done

Build succeeds, relevant tests pass (named), behaviour checked on a
real device (named; low-end for performance-sensitive work), glass ON
and OFF checked for UI changes, `FEATURES.md`/`CHANGELOG.md` updated.
Never claim success for anything not implemented and verified.
