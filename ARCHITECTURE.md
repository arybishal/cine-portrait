# Cine Portrait — Architecture

Planned architecture. Status: concept / pre-build; no code exists yet.
This document is the blueprint the first build follows, and is updated
whenever the real code diverges from it. Product behaviour is defined in
`DESIGN.md`; UI elements in `ELEMENTS.md`.

## Principles

1. **Low-end first.** Small download, hardware decoding, sampled
   analysis, cached results. If a feature cannot run acceptably on a
   2–3 GB RAM phone, it is redesigned or deferred — not shipped heavy.
2. **Offline, on-device.** No account, no server dependency for the
   core. The only planned network use is optional online subtitle
   search (free/open sources) and, much later, network playback.
3. **One player core.** Movies and Reels share the same playback engine
   and surface handling; they differ in chrome, gestures and paging.
4. **Material is a parameter.** Liquid Glass on/off changes surface
   material only, driven by one settings value (see `ELEMENTS.md`).

## Planned module layout (single Android app, Kotlin + Compose)

Start as one `app/` module with clear packages; split into Gradle
modules only when build times or boundaries demand it.

```
app/
  ui/            Compose screens: home, movies, reels, folders, player,
                 settings; shared elements (glass-aware components)
  player/        Media3/ExoPlayer setup, surface lifecycle, watchdog,
                 track selection (audio/subtitles), gestures
  reframe/       Face detection, speaker scoring, crop controller,
                 scene-cut detection, crop-map cache
  library/       Media scanning, folder index, import-by-reference,
                 classification (Movies/Reels), metadata probe cache
  subtitles/     Embedded/external tracks, online search, styling, sync
  settings/      Preferences (theme, glass toggle, reframe defaults,
                 gesture toggles, per-movie memory)
  data/          Local database (library items, resume positions,
                 per-movie settings, crop maps, classification overrides)
```

Dependency versions are centralised in `gradle/libs.versions.toml`:
Media3, Backdrop (Liquid Glass), face-detection library, Compose BOM.

## Data flow

```
Device storage ──scan/probe──▶ Library index (DB)
                                  │  classify: Movies / Reels / Folders
                                  ▼
                         Home · Movies · Reels · Folders UI
                                  │  tap
                                  ▼
                    Player core (Media3) ──▶ GPU surface ──▶ screen
                                  │                ▲
                    audio (voice activity)   crop transform (shader)
                                  │                │
                                  ▼                │
                    Reframe pipeline: detect → score speaker →
                    smooth crop → crop map (cached per movie)
```

## Library and import model

- **Scan:** query device media for videos; group by containing folder;
  **only folders with at least one video** are shown. SD card / USB-OTG
  volumes are included when present and permitted.
- **Probe on entry:** container, video codec/profile/bit depth,
  resolution, fps, bitrate, audio codecs, subtitle tracks. Cached in
  the database so badges and pre-flight checks are instant.
- **Import by reference:** an imported item stores a durable reference
  (URI/permission) to the existing file plus probed metadata. No bytes
  are copied. "Copy into Cine Portrait" is an explicit option that
  creates an app-owned copy. If a referenced file disappears, the card
  shows that honestly and offers relink or remove.
- **Classification:** landscape + long → Movies; portrait + short →
  Reels; otherwise Folders/All. Known download folders (Instagram,
  TikTok, Facebook) hint Reels. Camera folders are excluded from Reels
  unless the user opts a folder in. User overrides ("Move to Movies /
  Move to Reels") are stored and win over heuristics.
- **Per-item state:** resume position, chosen audio/subtitle track,
  speed, reframe mode, zoom, favourite, classification override.

## Player engine

- **Media3 / ExoPlayer** primary; hardware video decoding first.
- **FFmpeg decoder extension** for audio codecs the phone lacks
  (DTS/AC3 class); only needed decoders compiled in; licensing checked
  before release. Software video decode is a guarded fallback (capped
  resolution, frame dropping, reduced reframe analysis, battery/heat
  warning), never the default.
- **Pre-flight check** before play: probed file metadata vs the phone's
  decoder capabilities (`MediaCodecList`) → library badge ("Plays
  smoothly" / "May use more battery" / "Sound only on this phone") and
  the decode decision tree in `DESIGN.md` §10.3.
- **Surface lifecycle:** keep/reattach the video surface across pause,
  mini-player, PiP and rotation; never release the decoder on a simple
  pause. On resume, verify the first frame renders.
- **Watchdog:** audio advancing but no new video frame for ~1.5s →
  stepped recovery without losing position: flush + seek to keyframe →
  recreate surface → fallback decoder (remembered per file). Logged
  locally. Full plan: `skills/playback-reliability/SKILL.md`.
- **Tracks:** dual-audio selection with language labels, audio delay,
  embedded/external subtitles, online subtitle search, styling and
  delay sync, chapters where present.
- **Gestures (movie player):** double-tap seek ±10s, pinch zoom (drag
  crop in Manual mode), horizontal swipe seek, edge vertical swipes
  volume/brightness, long-press 2×, tap toggles controls, swipe down
  minimises to mini-player. **No swipe-to-next-video here, ever.**
  Every gesture can be disabled in Settings; screen-lock disables all
  touch.

## Smart Reframe pipeline

1. **Decode to GPU surface;** portrait crop applied as shader/transform
   (nearly free).
2. **Detect faces** with a light model (ML Kit / MediaPipe BlazeFace
   class) on ~320px downscaled frames at 3–5 fps, not every frame.
3. **Score the speaker:** mouth movement per face matched against voice
   activity in the audio; hysteresis prevents flicker in fast dialogue.
4. **Move like a camera operator:** crop centre eases toward the
   speaker with capped speed and smoothing; scene-cut detection resets
   framing at cuts. Fallbacks: no face → largest/moving subject →
   centre crop; wide shots ease to a looser crop.
5. **Cache the crop map** (timestamp → crop centre/zoom) per movie.
   Replay uses the map with zero detection. Look-ahead/pre-scan is an
   option; battery-saver mode reduces detection rate.
6. **Modes:** Speaker, Face, Centre, Manual, Off. Follow-strength
   controls crop tightness.

Details and budgets: `skills/smart-reframe/SKILL.md`.

## Reels feed

- Vertical pager over the Reels-classified items, reusing the player
  core. Swipe up = next, down = previous, tap = pause/play, long-press
  = options (share, delete, move to Movies, speed). Short clips loop;
  slim progress line; no social buttons.
- **Preload next clip only**, low-resolution thumbnails for neighbours,
  decoding fully paused for off-screen clips (low-end budget).
- Reels never autoplays on app open; Home is the landing screen.

## Liquid Glass layer

- Backdrop library (https://github.com/Kyant0/AndroidLiquidGlass,
  docs https://kyant.gitbook.io/backdrop,
  `io.github.kyant0:backdrop:<version>`, pinned). No high-level
  components ship with it; build from its examples (LiquidBottomTabs,
  LiquidButton, LiquidToggle, LiquidSlider) and tutorials.
- Applied to: floating bottom navigation, player pill buttons and
  controls, bottom sheets, toggles/sliders, floating menus, search
  bar, mini-player, toasts — exactly as specified in `ELEMENTS.md`.
- One settings value (`glassEnabled`, default **true**) flows to every
  element component. **Never auto-disabled** for device power; the
  Settings toggle is the only switch. Glass OFF renders the same
  layout in solid/flat-translucent material.
- Glass only on small floating surfaces, never full-screen over video.

## Settings and persistence

Local database + preferences only; nothing leaves the device except
explicit user actions (share sheet, subtitle search queries). Settings
backup/export is a later feature. Crop-map cache size is visible in
Settings with one-tap cleanup.

## Later / out of scope for v1

Two-speaker split view, dialogue boost, auto scene chapters, dual
subtitles, hidden folder with PIN, network streams (URL/SMB/DLNA),
cast to TV, watch-together, on-device auto-subtitles, iPhone version.
Each is gated on the low-end budget and listed in `FEATURES.md`.
