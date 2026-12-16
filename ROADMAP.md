# Cine Portrait — Roadmap

Build order in phases. Each phase has exit criteria: do not start the
next phase on top of a phase whose exit criteria are unmet without
recording why in `DECISIONS.md`. Status of every feature is tracked in
`FEATURES.md`; nothing below is built yet.

## Phase 0 — Documentation and concept (current)

Design, elements, architecture, features, decisions, testing, privacy
and skill files; screen mockups.

**Exit:** `DESIGN.md`, `ELEMENTS.md`, `ARCHITECTURE.md`, `FEATURES.md`,
this roadmap, `DECISIONS.md`, `TESTING.md`, `PRIVACY.md` and the skill
files exist and agree with each other. Open decisions that block Phase 1
(minimum Android version, accent colour final pick) are recorded.

## Phase 1 — Player + library skeleton (usable app)

- Android project scaffold: Kotlin + Compose, `app/` module,
  `gradle/libs.versions.toml`, package name
  `app.cineportrait.player` (see `DECISIONS.md`).
- Media3/ExoPlayer playback with correct surface lifecycle.
- Library scan; Home / Movies / Folders tabs (Reels tab present,
  feed may be basic); only folders with videos shown.
- Portrait centre-crop playback; gestures (double-tap seek, pinch,
  swipe seek/volume/brightness, tap controls); resume + Continue
  watching.
- Liquid Glass navigation and player pills via Backdrop, with the
  Settings on/off toggle working from day one (never auto-off).
- Dual-audio and embedded/external subtitle track selection.

**Exit:** a landscape movie from device storage plays full-screen in
portrait (centre crop) with working gestures, audio/subtitle selection
and resume, on the low-end test phone, glass ON and OFF. Build/run
commands in `README.md` replaced with verified ones.

## Phase 2 — Folders, import and classification

- Import by reference with durable permissions; explicit copy option;
  missing-file state + relink.
- Metadata probing + cache; resolution/dual-audio/subtitle badges.
- Auto-classification Movies/Reels/Folders with user override.
- Search, sort, file-info sheet, rename/delete/share.

**Exit:** importing a large movie adds no duplicate storage; a moved
file is reported honestly; classification is correct on the test-media
set and overrides stick.

## Phase 3 — Reels feed

- Full-screen vertical pager for portrait clips; swipe up/down, tap
  pause, loop, slim progress, long-press options; no social buttons.
- Preload next clip only; off-screen decoding fully paused.
- Camera folders excluded unless opted in.

**Exit:** a folder of downloaded portrait clips swipes smoothly on the
low-end phone with no decoding of off-screen clips; movie player
gestures unchanged (no swipe-to-next in movies).

## Phase 4 — Face-follow reframe (in progress)

- Light face detection on downscaled frames (3–5 fps); smoothed crop
  following the largest/most central face; scene-cut resets; fallbacks
  (subject → centre); Face/Centre/Manual/Off modes; follow strength.
- Plus crop-map caching now (listed under Phase 5 in this roadmap):
  saved on first Face viewing, replay uses it with detection off,
  size visible and clearable in Settings.

**Exit:** crop follows a face smoothly without jitter or flicker on
test clips, within the performance budget in
`skills/smart-reframe/SKILL.md`, on the low-end phone.

**Status (2026-12-16):** build 0.4.0-debug checks face follow, glide,
scene-cut reset, centre fallback, crop-map save/replay and Settings
cache size on the Android 9 emulator only. Not yet checked on a
low-end phone; exit criterion is not met until that run is done.

## Phase 5 — Speaker detection + crop map (in progress)

- Mouth-movement + voice-activity speaker scoring with hysteresis;
  Speaker mode as default.
- Look-ahead/pre-scan option; per-movie crop-map cache; replay with
  zero detection; cache size visible + cleanup in Settings.
- Battery-saver analysis mode.

**Exit:** two-person dialogue test clips keep the speaker framed and
switch on dialogue change without flicker; second viewing uses the
crop map and measurably costs less battery/CPU than first viewing
(measured, not assumed).

**Status (2026-12-16):** build 0.5.0-debug has Speaker mode as default
(mouth movement × voice activity from the audio track, 500 ms
challenger persistence), crop-map save/replay and the battery-saver
toggle. Checked on the Android 9 emulator with a generated two-person
dialogue clip: all four dialogue changes switched, a 220 ms blip did
not, framing glided; replay loaded the map with detection off and used
about 19% vs 21% of one core (emulator software decoder dominates).
Not built: look-ahead/pre-scan (optional in the skill). Not checked on
a real low-end phone, so the Phase 4 and Phase 5 exits are not met yet
(see `DECISIONS.md`).

## Phase 6 — Playback reliability and subtitles depth (in progress)

- Pre-flight codec check + library badges; FFmpeg audio fallback;
  pause→sound-only watchdog with stepped recovery and local logging.
- Online subtitle search (legal/open source only), styling, delay
  sync; seek-bar thumbnails; chapters; PiP, background audio,
  mini-player; A–B repeat, sleep timer, bookmarks; screenshot;
  screen lock; per-movie memory.

**Exit:** the full `TESTING.md` matrix passes on low-end, mid-range
and flagship phones, including MKV samples and pause/resume
scenarios. No build ships if pause→resume or MKV samples fail on the
low-end phone.

**Status (2026-12-16):** build 0.6.0-debug adds dual-audio selection
kept per movie, embedded + external subtitles, online subtitle search
(MySubs.org, explicit action only), subtitle styling and delay sync,
speed 0.25×–3× with long-press 2×, sleep timer, A–B repeat,
Picture-in-picture, background audio and per-movie memory. Checked on
the Android 9 emulator only (see `CHANGELOG.md` and `FEATURES.md`).
Not built from this phase: seek-bar thumbnails, chapters, bookmarks,
screenshot, screen lock, mini-player. The Phase 6 exit (full
`TESTING.md` matrix on low-end, mid-range and flagship phones) is not
met; no real phone has been used yet.

## Phase 7 — Polish and first public release (v1)

- First-run flow (welcome, one permission ask, 10s demo, no sign-up),
  skeleton loading, shared-element transitions, accessibility pass
  (TalkBack, reduced motion, large targets).
- Final icon and accent colour; store listing assets; privacy policy
  published; Play Console checks (package name availability confirmed
  at first upload, data-safety form, permissions declarations).
- Signed release build; staged rollout.

**Exit:** release checklist in `skills/release/SKILL.md` complete;
listing makes no claim the app has not verified on device.

**Status (2026-12-16):** release prep done: signed release build
(1.0.0, versionCode 7, AAB + APK), listing copy, screenshots from the
real app, privacy policy HTML and permission explanations prepared in
`store/`, and release checklist written. Not done and blocking exit:
low-end phone run (pause→resume + MKV), publishing the privacy policy at
a stable URL, final icon, LGPL licence check, and Play Console checks
(package-name availability, data-safety form) which require an upload.
No upload was made.

## After v1 (later, gated on low-end budget)

Two-speaker split, dialogue boost, auto scene chapters, dual
subtitles, hidden folder, storage helper, widget, network playback,
cast, on-device auto-subtitles, iPhone version. Each needs a
`DECISIONS.md` entry and a `FEATURES.md` scope change before work
starts.
