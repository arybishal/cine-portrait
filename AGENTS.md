# Cine Portrait — Builder Instructions

Instructions for anyone building this project, human or coding agent.
Read this file first, then `DESIGN.md`, `ELEMENTS.md` and
`ARCHITECTURE.md`. The relevant `skills/*/SKILL.md` file is required
reading before working in that area.

## What this project is

Cine Portrait (सिने पोर्ट्रेट) is an Android-first (iPhone later) video
player. Landscape movies play full-screen in portrait with **Smart
Reframe** following the speaking character. Downloaded portrait clips
play in a swipe-up **Reels** feed. Tabs: **Home · Movies · Reels ·
Folders**. Status: concept / pre-build until `FEATURES.md` and
`CHANGELOG.md` say otherwise with evidence.

## Hard constraints (never break these)

1. **Low-end phones first.** Must run well on small, low-power,
   low-budget phones (2–3 GB RAM class). Judge every choice against
   that: sampled/downscaled detection, hardware decoding first, small
   download (ABI splits), no heavy always-on work.
2. **Palette.** White / light cool-grey background, near-black text,
   deep teal accent (candidate). **No yellow, no orange, no warm beige
   palette** anywhere — UI, mockups, store assets.
3. **Liquid Glass is never auto-off.** Glass is ON by default for every
   user and every phone, however weak. The only switch is the user's
   Settings → Liquid Glass toggle. Never disable it based on device
   power, frame rate, or battery without the user choosing it.
4. **Swipe-up only in Reels.** Vertical swipe = next/previous clip in
   the Reels feed only. In the movie player, vertical swipes are
   volume/brightness; an accidental swipe must never exit the film.
5. **Import by reference, not copy.** Import records the file's existing
   location. Copying into the app is an explicit user option only.
   Never silently duplicate large files.
6. **Folders shows only folders containing videos.** No empty folders,
   no file-manager clutter.
7. **Offline core, on-device analysis.** No account, no sign-up, no
   upload of movies, no ads in the player. See `PRIVACY.md`.
8. **Glass only on small floating surfaces** (navigation, pills,
   sheets, menus). Never full-screen backdrop blur over a playing movie.
9. **Elements come from `ELEMENTS.md`.** Build each element once as a
   shared component with a `glass: Boolean` parameter. Never fork
   layouts per state; switching glass changes material only. New
   element needed? Add it to `ELEMENTS.md` (both states) first, then
   build it.
10. **Local player only.** The app ships no movies/content and offers
    no downloading of copyrighted content. Subtitle search uses a
    legal/open source only. Permissions minimal, each plainly
    explained; privacy policy kept in sync (`PRIVACY.md`).
11. **Package name** is `app.cineportrait.player` (recommended;
    availability only confirmed in Play Console at first upload, and
    permanent once published).
12. **Modern interaction only.** Bottom sheets, not dialogs; spring
    motion 250–350ms; controls fade, never pop; pill toasts, not
    blocking alerts (destructive actions excepted, in a rounded sheet).

## Honesty rules

- **Never claim success for anything not implemented and verified.**
  "Built", "works", "tested", "smooth on low-end" each require the
  actual build/run/test behind them, on the stated device.
- **Never fabricate statistics** — performance numbers, view counts,
  codec support rates, store data. Measure or say "not measured yet".
- Keep `FEATURES.md` status truthful: planned → building → done →
  verified on device. "Done" means code exists; "verified" means it
  was run and checked, with the device/file named.
- Report limits plainly (e.g. portrait crop softness on 1080p, codecs a
  phone cannot decode) instead of hiding them in the UI or docs.
- Documentation describes the app name, design concepts and features
  only. Do not add personal names or third-party product endorsements
  as design inspiration to project files.

## Working agreements

- **Before coding a phase**, read its `ROADMAP.md` entry and exit
  criteria, the matching skill file, and the relevant `DESIGN.md`
  sections. Update `FEATURES.md` when status changes, in the same
  change.
- **Decisions** go in `DECISIONS.md` (one entry: date, decision,
  reason, alternatives). Do not silently reverse a logged decision;
  add a superseding entry.
- **Dependency versions** live only in `gradle/libs.versions.toml`
  (once code exists). Pin the Backdrop version; check its minimum
  Android/Compose requirements against the low-end target before
  upgrading.
- **Playback changes** must respect the pre-flight check and watchdog
  plan (`DESIGN.md` §10, `skills/playback-reliability/SKILL.md`).
  Never release a build where pause→resume or MKV samples fail on the
  low-end test phone (see `TESTING.md`).
- **Smart Reframe changes** must respect the performance budget in
  `skills/smart-reframe/SKILL.md`: detection sampled and downscaled,
  crop map cached, replay without detection.
- **Test media:** only sample/Creative Commons clips; never commit
  copyrighted movies. See `test-media/README.md`.
- **Secrets:** signing keys, keystores, API keys never enter the repo.
  `.gitignore` covers the known cases; check before committing.

## Build / test commands

The app module exists (Phase 1). Toolchain used for the first verified
debug build (2026-12-16): JDK 25 (OpenJDK 25.0.4, Android Studio JBR),
Android Gradle Plugin 9.5.3, Gradle 9.6.0 (wrapper committed), Kotlin
2.4.21, compileSdk 37.2, targetSdk 36, minSdk 26.

```bash
./gradlew assembleDebug   # verified
./gradlew testDebugUnitTest  # verified (2026-12-16, 40+ unit tests pass)
./gradlew installDebug    # not verified yet (APK installed via adb install -r / pm install)
./gradlew connectedAndroidTest  # not verified yet (no instrumented tests exist)
```

Update this section with the real result each time a command is added or
changes. Do not present unrun commands as verified.

## Definition of done for a change

1. Code builds; relevant tests pass (state which).
2. Behaviour checked on a real device or emulator (state which; a
   low-end device for anything performance-sensitive).
3. `FEATURES.md` / `CHANGELOG.md` / `DECISIONS.md` updated if the
   change affects them.
4. No hard constraint above violated; glass ON and OFF both checked
   for any UI change.
