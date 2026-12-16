# Cine Portrait — Decision Log

One entry per decision: date, decision, reason, alternatives. Never
silently reverse a decision — add a superseding entry that references
the old one. Open decisions are listed at the end.

## 2026-12-16 — Android first, iPhone later
Ship Android first; iPhone only after Android proves the concept.
Reason: target users and low-end testing are Android-centred; one
platform keeps the performance budget honest.

## 2026-12-16 — Smart Reframe is the headline feature
Portrait full-screen playback following the speaking character is the
reason the app exists and leads store listing and onboarding. The
Reels feed is the daily-habit supporting feature, not the headline.

## 2026-12-16 — Four tabs: Home · Movies · Reels · Folders
Settings behind an icon, not a fifth tab. Home lands first (Continue
watching, New in Reels, recent folders); Reels never autoplays on open.

## 2026-12-16 — Folders shows only folders containing videos
Clean file-manager view with no empty folders or clutter.

## 2026-12-16 — Import by reference, not copy
Import records the file's existing location; copying into the app is
an explicit option. Reason: duplicating multi-GB movies destroys
storage on low-end phones. Missing files are reported honestly with
relink.

## 2026-12-16 — Swipe-up only in the Reels feed
Swipe next/previous exists only in Reels. In the movie player vertical
swipes are volume/brightness; an accidental swipe must never exit a
film.

## 2026-12-16 — Auto-classify, user can correct
Landscape + long → Movies; portrait + short → Reels; rest →
Folders/All. Download folders (Instagram/TikTok/Facebook) hint Reels;
camera videos excluded from Reels unless opted in. Overrides are
remembered.

## 2026-12-16 — Palette: cool neutrals + deep teal, no warm palette
White / light cool-grey background, near-black text, deep teal accent
(candidate; final pick from mockups). No yellow, no orange, no warm
beige anywhere. Dark theme near-black with the same accent.

## 2026-12-16 — Liquid Glass via Backdrop library
Use Backdrop (https://github.com/Kyant0/AndroidLiquidGlass,
Apache-2.0; docs https://kyant.gitbook.io/backdrop;
`io.github.kyant0:backdrop:<version>`, pinned at build time) for the
translucent glass material on navigation, player pills, sheets,
toggles and sliders. It ships no high-level components; build from its
examples (LiquidBottomTabs, LiquidButton, LiquidToggle, LiquidSlider).
Alternatives considered: hand-rolled blur (more code, worse
refraction), no glass (loses the modern identity).

## 2026-12-16 — Liquid Glass never auto-off; Settings toggle only
Glass is ON by default for every user and every phone, however weak,
so everyone experiences it even if slower. The only switch is
Settings → Liquid Glass on/off, switching material only, same layout.
Never disable based on device power. Glass only on small floating
surfaces, never full-screen over video.

## 2026-12-16 — Every element pre-planned in both glass states
`ELEMENTS.md` defines all reusable elements in Glass ON and Glass OFF
states. Builders implement each once with a `glass: Boolean`
parameter; new elements are added to that file before being built.

## 2026-12-16 — Media3/ExoPlayer + FFmpeg audio fallback
Primary engine Media3/ExoPlayer, hardware decoding first; FFmpeg
decoder extension for audio codecs phones lack (DTS/AC3 class),
only needed decoders compiled in, licensing checked before release.
Software video only as a guarded fallback. libmpv is plan B;
libVLC not first choice. Full reasoning: `DESIGN.md` §10.

## 2026-12-16 — Pre-flight codec check and pause watchdog are required
Probe files on library entry, badge compatibility in plain language
before play, and auto-recover pause→sound-only failures in steps.
No release if pause→resume or MKV samples fail on the low-end phone.

## 2026-12-16 — Offline core, no account, on-device analysis
No sign-up, no upload of movies, no ads in the player. Only planned
network use: optional online subtitle search from a legal/open source.

## 2026-12-16 — Store title carries the differentiator
Working name "Cine Portrait"; store title direction
"Cine Portrait: Portrait Movie Player". A web search on 2026-12-16
found no exact "Cine Portrait" app on Google Play, but the "Cine…"
player space is crowded. Search absence is not trademark clearance;
re-check in Play Console at listing time.

## 2026-12-16 — Android package name
Recommended package name: `app.cineportrait.player`
(branding-based reverse-domain style, avoids conflict with existing players).
A web search on 2026-12-16 found no Play listing for "cineportrait",
but final availability is only confirmed in Play Console at first
upload — that check is part of the release checklist. The package
name is permanent once published, so confirm before first upload.

## 2026-12-16 — Play Store uploadability posture
The app is a local video player only: it ships no movies or content,
offers no downloading of copyrighted content, and plays files already
on the user's device. Subtitle search must use a legal/open source
with terms checked. Permissions are minimal, each with a plain
explanation. A published privacy policy is required before submission
(see `PRIVACY.md` and `skills/release/SKILL.md`).

## 2026-12-16 — Minimum Android version: Android 8.0 (API 26)
Resolves the open decision that blocked Phase 1. minSdk 26, targetSdk
36, compileSdk 37.2. Reason: Android 8.0 is the oldest version still
found on 2–3 GB low-end phones in target markets; newer Android
library requirements (compileSdk 37, Backdrop 2.0.2 built for Compose
1.13) are met without dropping Android 8/9 devices. Backdrop itself
allows API 21, but its blur needs Android 12 (API 31) and refraction
needs Android 13 (API 33); on older versions glass draws tint,
highlight and shadow and is still ON (never auto-off). Alternatives:
API 21 (more devices, more old-Android risk), API 28+ (drops Android
8), API 31+ (drops many low-end phones, simpler glass).

## 2026-12-16 — Accent colour and cool neutral tokens (final for now)
Accent: deep teal `#0F766E` (light) and `#2BB3A3` (dark). Light
background `#F5F7F9`, surface `#FFFFFF`, text `#1A1A1C`, secondary
text `#5D686C` (cool grey). Dark background `#101012`, surface
`#1C1C1F`, text `#F2F5F5`. This replaces the warm grey secondary text
(`#6E6A64`, `#A7A29A`) and warm off-white (`#F5F3F0`) listed as
starting tokens in `DESIGN.md` §2, to keep the palette fully cool.
Alternative: keep the warm text tones (rejected: clashes with hard
constraint 2). Can still be changed by a superseding entry.

## 2026-12-16 — Phase 1 toolchain and pinned versions
Android Gradle Plugin 9.5.3, Gradle 9.6.0 (wrapper in repo), Kotlin
2.4.21 (Compose compiler plugin), Compose BOM 2026.12.00, Media3
1.11.1, Backdrop 2.0.2 pinned. JDK 25 (Android Studio JBR). Reason:
Backdrop 2.0.2 is built against Kotlin 2.4.21 and Compose 1.13;
AGP 9.5.3 requires Gradle 9.6.0. Alternatives: older AGP (would not
match the Compose 1.13 / Backdrop requirement without downgrading
Backdrop).

## 2026-12-16 — Phase 1 player scope: centre crop only
Phase 1 ships portrait centre-crop playback and Off (fit landscape)
only. Speaker, Face and Manual modes stay in Phase 4–5 per ROADMAP.
Reels tab is a basic list of portrait clips that open the player; the
swipe-up feed stays in Phase 3. Reason: follow the roadmap phases;
do not claim Smart Reframe before it exists.

## 2026-12-16 — Phase 4 face detection: platform FaceDetector, 4 fps, 320 px
Use `android.media.FaceDetector` on a 320 px-wide downscaled frame
grabbed with `TextureView.getBitmap` on a background thread, sampled at
4 per second. Reason: zero new dependency and zero app size, fully
offline (no Play Services download or model asset on low-end phones).
First measurement on the API 28 emulator: 6 ms average per detection.
Crop path smoothing uses a 0.28 s time constant with a 0.55 source-width/sec
speed cap; scene cuts and seeks snap instead. Alternatives: ML Kit /
MediaPipe BlazeFace (better accuracy, larger size or Play Services
requirement; revisit if accuracy or low-end numbers demand it).

## 2026-12-16 — Crop-map cache lands in Phase 4 (text file per movie)
The roadmap listed crop-map caching under Phase 5, but Phase 4 needs
replay cost measured against live detection, so it is built now. One
small text file per movie in `filesDir/crop_maps`, keyed by a hash of
the video key, with a size+duration signature to reject stale maps
after the file changes. Samples are sorted and de-duplicated by
timestamp on save and load. Replay interpolates between samples and
runs no detection. Cache size and Clear are in Settings.

## 2026-12-16 — Phase 5 speaker scoring: mouth movement × voice activity, no new dependency
Speaker mode scores each detected face by its mouth movement (mean
luma change above a noise floor inside the mouth box of the 320 px
sample frame, strongest change against the last 3 samples) multiplied
by voice activity from the audio track. Voice activity is measured as
RMS of the decoded PCM through a pass-through Media3 audio processor
(`VoiceActivityTap`) with a 320 ms hold and an adaptive noise floor:
no microphone, no permission, no extra decode pass, no model. Hysteresis:
per-face mouth envelope decays with a 300 ms time constant; a challenger
must beat the current speaker by at least 0.04 score and keep doing so
for 500 ms before the crop turns to it. First pick waits one sample for
mouth data instead of guessing from face size. Measured on the API 28
emulator with a generated two-person dialogue clip: 4 dialogue switches
for 4 dialogue changes, none for a 220 ms blip. Alternatives: ML Kit /
MediaPipe face landmarks (better accuracy, larger size or Play Services),
audio source separation (too heavy for 2–3 GB phones).

## 2026-12-16 — Phase 5 started while Phase 4 exit is still open
ROADMAP says not to start a phase on top of an unmet exit without
recording why. Phase 4's exit needs a low-end phone run, and no low-end
phone was connected; the user asked for Phase 5 work now. Speaker mode,
battery-saver analysis and crop-map replay are built and checked on the
Android 9 emulator only. Low-end phone verification (CPU, battery, heat,
real dialogue audio) is still required before Phase 4 or Phase 5 exits
are met. Look-ahead/pre-scan is optional in the skill and is not built;
the crop map covers the replay-without-detection requirement.

## 2026-12-16 — Phase 6 subtitle search source: MySubs.org public API
Online subtitle search uses the MySubs.org read-only JSON API
(`https://mysubs.org/api/v1`): free, no API key, no sign-up, documented
limit 60 requests per minute per IP; search by title, list subtitles per
title, download SRT/VTT from `https://mysubs.org/s/{id}.srt`. Subtitle
files are community uploads; copyright belongs to their uploaders and
the site has a DMCA page. The app sends only the search text the user
submits (prefilled with the file name, editable), never the video file,
its path or a hash; it downloads a file only when the user taps a
result. This adds the `INTERNET` permission to the manifest; `PRIVACY.md`
and the in-app About text say so. Alternatives: OpenSubtitles (needs an
API key/account and has a small free quota), Wyzie (needs a key) —
rejected to keep the app key-free and account-free. If MySubs changes
its terms or API, replace the client in `data/SubtitleSearch.kt`.

## 2026-12-16 — Phase 6 subtitles: external files parsed in-app, embedded via ExoPlayer
External and downloaded subtitles (SRT/VTT) are parsed by a small local
parser (`SubtitleParser`) and drawn as an app overlay, not passed to
ExoPlayer as a subtitle track. Reason: delay can then be applied in both
directions locally, and no MediaItem rebuild/re-prepare is needed when a
subtitle is added. Copies are saved in `filesDir/subtitles` so per-movie
memory can restore them. Embedded tracks still come from ExoPlayer cues;
positive delay uses a pending window based on cue arrival time, and
negative delay cannot show a cue before the decoder delivers it (shows at
original time). ASS/SSA styling is not rendered. Subtitle style (size,
colour, background) is a global setting in `SettingsStore`; delay is per
movie in `MovieMemoryStore`.

## 2026-12-16 — Phase 6 scope and background audio without a foreground service
Built from the Phase 6 list: dual-audio selection, embedded + external
subtitles, online subtitle search, subtitle styling + delay, speed
0.25×–3× with long-press 2×, sleep timer, A–B repeat, PiP, background
audio, per-movie memory. Not built from the same roadmap phase: seek-bar
thumbnails, chapters, bookmarks, screenshot, screen lock, mini-player.
Background audio keeps the ExoPlayer instance alive when the activity
stops, pauses reframe analysis and the watchdog, and adds no foreground
service or notification; the OS may stop long background playback, so
long sessions and screen-off were not tested. A–B repeat and sleep timer
are checked in the 350 ms position ticker, so B can overshoot by up to
about 0.5 s at 1.5×. Per-movie memory is a local text record per movie
key in SharedPreferences (`cine_portrait_movie_memory`).

## Open decisions
- Final app icon (current icon is a simple placeholder).
- Free vs paid vs free-with-premium (e.g. Speaker mode free, extras
  premium).
- Face-detection library final choice (ML Kit vs MediaPipe class),
  judged on low-end performance and app size.
