# Cine Portrait

**सिने पोर्ट्रेट — Watch movies in portrait.**

Cine Portrait is a mobile video player concept for downloaded movies. A
landscape film plays **full-screen in portrait**, like a Reel, and the
visible crop automatically follows the character who is speaking
(**Smart Reframe / Auto Director**). When dialogue passes to another
character, the frame glides to them; when the scene changes, it
re-centres. The viewer touches nothing, and never has to rotate the phone.

Downloaded portrait clips (from Instagram, TikTok, Facebook and similar)
get their own full-screen **Reels** feed with swipe-up navigation, so all
downloaded video lives in one calm place instead of the gallery.

- **Platform order:** Android first, iPhone later.
- **Package name (recommended):** `app.cineportrait.player` — branding-based
  reverse-domain style. A web search on 2026-12-16 found no Play listing
  for "cineportrait", but final availability is only confirmed in Play
  Console at first upload.
- **Status:** Phase 7 release prep (1.0.0, versionCode 7). Signed release
  AAB and APK built; Play Store listing, screenshots, privacy policy and
  permission explanations prepared in `store/`. Phases 1-6 features build
  and were checked on an Android 9 (API 28) emulator only; not yet checked
  on a real low-end phone, so the TESTING.md release rule (pause→resume and
  MKV on a low-end phone) is not met. See `FEATURES.md`, `CHANGELOG.md`
  and `store/release-checklist.md`.

## The app at a glance

Four tabs, floating pill bottom navigation: **Home · Movies · Reels ·
Folders**. Settings sits behind an icon, not a fifth tab.

- **Home** — Continue watching first, then "New in Reels", then recent
  folders.
- **Movies** — imported and detected landscape videos as poster cards with
  compatibility badges; Smart Reframe is the default play mode.
- **Reels** — full-screen portrait feed of downloaded portrait clips;
  swipe up/down for next/previous, tap to pause, loop short clips, slim
  progress line. No like/comment buttons: it is a player, not a social app.
- **Folders** — a clean file-manager view showing **only folders that
  actually contain videos**, each with thumbnail, video count and total
  size. SD card / USB-OTG folders appear here too.

Key behaviours (see `DESIGN.md` for the full concept):

- **Smart Reframe modes:** Speaker (default), Face, Centre, Manual, Off
  (full landscape fit), with follow-strength control and one-tap landscape
  escape at any moment.
- **Import by reference, not copy.** Importing a movie records where the
  file already is; it does not duplicate gigabytes of storage. Copying
  into the app is an explicit option. Missing/moved files are reported
  honestly with a relink option.
- **Auto-classify, user can correct.** Landscape + long → Movies;
  portrait + short → Reels; the rest → Folders/All. Long-press to move an
  item; the choice is remembered. Camera videos do not flood Reels by
  default.
- **Swipe-up belongs only to the Reels feed**, never to the movie player,
  where vertical swipes mean volume/brightness.
- **Player essentials:** dual-audio track selection, subtitles (embedded,
  external file, online search from free/open sources, styling, delay
  sync), pinch-to-zoom, double-tap seek, swipe seek/volume/brightness,
  speed control, resume, PiP, background audio, mini-player, screen lock.
- **Liquid Glass UI:** floating navigation, player pills and bottom
  sheets use a translucent glass material (see below). It is **never
  turned off automatically** on weak phones; Settings has an on/off
  toggle and the choice is always the user's.

## Design direction

Clean, calm, minimal: generous whitespace, soft rounded surfaces
(cards 24dp, sheets 28dp top corners, pill buttons), friendly type,
content first, one thing per screen, options in slide-up bottom sheets
instead of dialogs or new pages.

Palette: white / light cool-grey background, near-black text, **deep
teal** accent (candidate, final pick from mockups). **No yellow, no
orange, no warm beige palette.** Dark theme: near-black background,
off-white text, same teal accent. Every reusable element is pre-planned
in both Glass ON and Glass OFF states in `ELEMENTS.md`.

Mockups live in `mockups/` (v1 screens), `mockups-v2/`, `mockups-v3/`
(cool palette) and `mockups-v4-liquid-glass/` (glass navigation and
player). The cool-palette and liquid-glass sets are the current visual
reference; the warm-toned v2 set is superseded.

## Tech stack (planned)

- **Language/UI:** Kotlin + Jetpack Compose (Android first).
- **Playback:** Media3 / ExoPlayer as the primary engine, hardware
  decoding first, plus the Media3 FFmpeg decoder extension for audio
  codecs phones lack (DTS/AC3 class). Software video decode only as a
  guarded fallback. See `DESIGN.md` §10 and
  `skills/playback-reliability/SKILL.md`.
- **Smart Reframe:** light on-device face detection on downscaled
  frames at 3–5 fps, speaker scoring by mouth movement matched to voice
  activity from the decoded audio track, smoothed crop movement, scene-cut
  resets, battery-saver analysis, and a cached per-movie **crop map** so
  replays skip detection. See `skills/smart-reframe/SKILL.md`.
- **Liquid Glass:** Backdrop library —
  https://github.com/Kyant0/AndroidLiquidGlass (Apache-2.0, Compose
  Multiplatform), documentation https://kyant.gitbook.io/backdrop,
  Maven `io.github.kyant0:backdrop:<version>` (pin the version when code
  starts). It ships no high-level components; build from its example
  components (LiquidButton, LiquidToggle, LiquidSlider,
  LiquidBottomTabs) and tutorials (glass bottom bar, glass bottom sheet,
  glass slider).
- **Hard constraint:** must run well on small, low-power, low-budget
  phones. Every design and engineering choice is judged against that
  first. Fully offline core: no account, no upload, analysis on-device.
  The only network use is optional online subtitle search on explicit
  user action (see `PRIVACY.md`).

## Building and running

The app module exists (`app/`, package `app.cineportrait.player`, Kotlin +
Jetpack Compose). Toolchain of the first verified debug build (2026-12-16):

- JDK 25 (OpenJDK 25.0.4, the Android Studio bundled JBR)
- Android Gradle Plugin 9.5.3, Gradle 9.6.0 (wrapper committed)
- Kotlin 2.4.21, Compose BOM 2026.12.00, Media3 1.11.1,
  Backdrop 2.0.2 (pinned in `gradle/libs.versions.toml`)
- compileSdk 37.2, targetSdk 36, minSdk 26, build-tools 36.0.0
- Android SDK path in `local.properties` (not committed)

Run with `JAVA_HOME` pointing at a JDK 25 (or 17+) install:

```bash
./gradlew assembleDebug   # verified: builds app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest  # verified (2026-12-16): 60 unit tests pass
./gradlew installDebug    # not run yet; the APK was installed with pm install -r
./gradlew connectedAndroidTest  # not verified: no instrumented tests exist yet
```

Verified run (2026-12-16): debug APK installed with `adb install -r` on an
Android 9 (API 28) emulator (Samsung G9650 image, 1080x1920). Not yet run
on a real low-end phone. See `skills/cine-portrait-build/SKILL.md`.

## Repository map

| Path | What it is |
|---|---|
| `DESIGN.md` | App name, design concept, screens, features, Liquid Glass, playback plan, home/folders/import/Reels concept |
| `ELEMENTS.md` | Every UI element pre-planned in Glass ON and Glass OFF states |
| `PROJECT-FILES.md` | Index of project files and their status |
| `README.md` | This file |
| `AGENTS.md` | Rules for anyone (human or coding agent) building this project |
| `ARCHITECTURE.md` | Modules, data flow, player engine, Smart Reframe pipeline, crop-map cache, library/import model, Reels pager |
| `FEATURES.md` | Feature checklist with status and MVP/later split |
| `ROADMAP.md` | Build phases with exit criteria |
| `DECISIONS.md` | Decision log |
| `TESTING.md` | Test matrix and release rule |
| `PRIVACY.md` | Privacy model and permissions in plain language |
| `CHANGELOG.md` | Version history from first build |
| `skills/` | Per-area build skills (build, Smart Reframe, playback reliability, Liquid Glass UI, library & Reels, release) |
| `mockups*/` | Screen mockups (visual reference) |
| `test-media/` | How to obtain legal test clips (never commit copyrighted movies) |

## Play Store posture

The app is a local video player only: it ships no movies or content,
offers no downloading of copyrighted content, and plays files already
on the user's device. Subtitle search uses the MySubs.org public API
(community uploads, explicit action only, search text only), permissions
stay minimal with plain explanations, and a published privacy policy is
required before submission (see `PRIVACY.md` and `skills/release/SKILL.md`).

## Honest limits

Cropping 16:9 to 9:16 keeps roughly one third of the width, so a 1080p
movie looks softer in portrait; 4K sources stay sharp. The app never
hides this and always offers one-tap return to full landscape. Store
title direction: "Cine Portrait: Portrait Movie Player" (re-check name
availability in Play Console at listing time; see `DECISIONS.md`).
