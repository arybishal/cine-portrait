# Cine Portrait — Features

Feature checklist with honest status. Update status in the same change
that moves it.

**Last checked build:** `0.6.0-debug` (Phase 6 player extras), run on
2026-12-16 on an Android 9 (API 28) emulator (OPPO PJJ110 image, x86_64,
8 GB RAM, software H.264 decoder). No real device, and no low-end 2–3 GB
test phone, has been used yet. "verified" still requires a named real
device.

Status meanings:

- **planned** — specified, no code.
- **building** — code in progress, not yet usable end to end.
- **done** — code exists and runs in a debug build.
- **verified** — checked on a real device (name the device and test
  files in the commit/notes). Performance claims require the low-end
  test phone.

Scope: **MVP** = first usable release; **v1** = first public release;
**later** = after v1 proves the concept.

## Core — Smart Reframe

| Feature | Scope | Status |
|---|---|---|
| Portrait full-screen playback of landscape movies, crop follows speaking character, glides on dialogue change, re-centres on scene cuts | MVP | building — Speaker mode (default) works on the API 28 emulator with a generated two-person dialogue clip: mouth movement × voice activity, all 4 dialogue changes switched, a 220 ms blip did not, glide per switch; Face mode works on the Phase 4 clip; not checked with real film voices or on a real/low-end phone |
| Reframe modes: Speaker (default), Face, Centre, Manual, Off | MVP | building — Speaker (default), Face, Centre, Manual (drag/pinch) and Off exist in the Reframe sheet; Speaker, Face, Centre and Off checked on the API 28 emulator; Manual drag and pinch not checked |
| Follow-strength control (tight ↔ loose crop) | v1 | building — slider in the Reframe sheet, saved in SettingsStore; not yet checked by drag |
| Look-ahead scan / pre-scan with cached crop map per movie | v1 | building — crop map is saved per movie on first Speaker/Face viewing and replayed with detection off (Speaker replay checked on emulator: 69 samples, zero live detection); look-ahead/pre-scan is optional in the skill and not built; cache size and Clear are in Settings (checked) |
| Fallbacks: no face → largest/moving subject → centre; wide shots ease out | MVP | building — face → held face → moving subject → centre fallback and wide-shot looser zoom are coded; centre fallback observed on a landscape scene on the emulator; moving-subject fallback only unit-tested |
| One-tap landscape escape, restore reframe on return to portrait | MVP | planned |
| Battery-saver analysis mode (fewer detections/sec) | v1 | done — toggle in the Reframe sheet, persisted; 2 samples/sec instead of 4 (checked on API 28 emulator: 28 samples over 20 s, 4 switches, CPU 17.3% vs 21.0% of one core live); not checked on low-end phone; detection pauses during software decode |
| Two-speaker split (stack both speakers top/bottom) | later | planned |
| Dialogue boost / night mode presets | later | planned |
| Auto scene chapters from scene-cut detection | later | planned |
| "Reel mode": jump between dialogue scenes | later | planned |

## Player essentials

| Feature | Scope | Status |
|---|---|---|
| Media3/ExoPlayer, hardware decoding first (MP4, MKV, AVI, MOV, WebM; H.264/H.265/AV1 where supported) | MVP | building (MP4 H.264/AAC test clip plays on emulator; other containers/codecs not tested) |
| FFmpeg audio fallback for unsupported codecs (DTS/AC3 class) | v1 | planned |
| Pre-flight codec check + plain-language library badges | v1 | planned |
| Pause→sound-only watchdog with stepped recovery | v1 | planned |
| Dual-audio track selection with language labels + audio delay | MVP | building — track selection with language labels checked on the API 28 emulator with a generated clip (English/Hindi AAC): Hindi selected, logged and restored per movie; audio delay not built |
| Subtitles: embedded tracks, external file add | MVP | building — embedded mov_text track shown on the API 28 emulator (cues at 2.0–5.0 s and 8.0–11.0 s appeared at 2040 ms and 8045 ms); external SRT added through the system file picker and shown as an app overlay (cues at 1.0–4.0 s and 12.0–15.0 s appeared at 1058 ms and cleared at 4059 ms); external files are parsed in-app (SRT/VTT), not by ExoPlayer; not checked on a real phone |
| Subtitles: online search from free/open sources | v1 | building — MySubs.org public read-only API (free, no key, no account; community uploads) only on explicit search; checked live on the API 28 emulator: query "inception" → 1 title (Inception, 2010, 78 subtitles), 50 subtitle entries listed, English file downloaded (1583 cues) and applied; only the search text is sent; not checked on a real phone |
| Subtitles: size/colour/background styling, delay sync | v1 | building — size 0.75–1.5×, colours White/Teal/Cool grey, background box toggle (global, in Subtitles sheet); delay −10…+10 s in 0.5 s steps (per movie). Checked on the API 28 emulator: Teal + Large text shown; embedded +1.5 s showed cues at 4038 ms and 10299 ms (originally 2.0 s and 8.0 s); external −1.0 s showed at 0 ms and cleared at 3028 ms. Limits: negative delay on embedded tracks shows at original time (no early display); positive delay on embedded cues uses arrival time, so seeking into the middle of a cue can shorten it; not checked on a real phone |
| Dual subtitles (two languages) | later | planned |
| Pinch-to-zoom; drag crop in Manual mode | MVP | building (Manual drag/pinch code exists and is in the Reframe sheet, not checked on device) |
| Double-tap seek ±10s (adjustable), swipe seek with preview | MVP | building (double-tap ±10s and swipe seek checked on emulator; adjustable, preview bubble only while dragging) |
| Swipe volume/brightness, long-press 2×, speed 0.25×–3× | MVP | building — swipe volume checked; swipe brightness code exists, not checked; speed slider 0.25×–3× with presets 0.25/0.5/1/1.5/2/3× checked on the API 28 emulator (1.5× set and restored); long-press 2× checked on the emulator (hold 550 ms → 2×, release restores previous speed); not checked on a real phone |
| Resume per movie + Continue watching | MVP | done (checked on API 28 emulator) |
| Seek-bar thumbnail previews | v1 | planned |
| A–B repeat, sleep timer, bookmarks | v1 | building — A–B repeat and sleep timer built; bookmarks not built. Checked on the API 28 emulator: A–B loop between 3871 ms and 9631 ms looped twice (position checked about 3 times/s, so B can overshoot by up to ~0.5 s at 1.5×); sleep timer 10/20/30/45/60 min and End of movie; End of movie cleared the timer when the clip ended; minute countdown expiry is unit-tested only (not waited out on device) |
| Screenshot (without controls); frame-by-frame while paused | v1 | planned |
| Background audio, PiP, mini-player | v1 | building — background audio and PiP built; mini-player not built. Background audio checked on the API 28 emulator: after Home the player kept running (saved position advanced 2750 → 8188 ms over 5 s in background) while reframe analysis and the watchdog paused; no foreground service or notification, so long background playback is not guaranteed and was not tested. PiP checked on the emulator: entered PiP mode and showed the floating window over the launcher with the video frame; not checked on Android 12+ PiP controls |
| Screen lock (touch lock) | v1 | planned |
| Audio boost + simple equaliser | later | planned |
| Chapter support | v1 | planned |
| Skip intro/recap button (manual marking first) | later | planned |
| Smart resume recap (replay last ~10s) | later | planned |
| Queue/playlist, play folder in order, shuffle | later | planned |
| Audio-only mode, auto-pause on headphone unplug/call | later | planned |
| Light sharpening/upscale toggle for portrait crop | later | planned |
| Colour presets (Natural, Vivid, Cinema, Night) | later | planned |
| Per-movie memory (audio, subtitle, speed, reframe, zoom) | v1 | building — stored locally per movie (SharedPreferences text record): audio track, embedded/external subtitle, subtitle delay, speed, reframe mode, zoom. Checked on the API 28 emulator across an app restart: restored speed 1.5×, Hindi audio, external subtitle and −1.0 s delay; reframe mode and zoom restore are coded but not checked by changing them |

## Library, folders, import, Reels

| Feature | Scope | Status |
|---|---|---|
| Home tab: Continue watching, New in Reels, recent folders | MVP | done (checked on API 28 emulator) |
| Movies tab: poster cards, duration, resolution/dual-audio/subtitle badges | MVP | done (poster cards, duration and resolution badge checked on emulator; dual-audio/subtitle badges need probing, Phase 2) |
| Folders tab: only folders containing videos, count + total size | MVP | done (checked on API 28 emulator; an empty folder on disk was not listed) |
| Import landscape videos by reference (no copy); explicit copy option; relink missing files | MVP | planned |
| Auto-classify Movies/Reels/Folders + user override remembered | MVP | building (shape + duration heuristic works; source-folder hint and user override not built) |
| Reels tab: full-screen portrait feed, swipe up/down, tap pause, loop, progress line | MVP | building (basic list of portrait clips opens the player; swipe feed is Phase 3) |
| Reels long-press options (share, delete, move to Movies, speed); no social buttons | v1 | planned |
| Search, sort (recent/name/size/duration), filter | v1 | planned |
| On-device thumbnails/posters, recent & favourites | MVP | planned |
| File info sheet (size, codec, tracks) | v1 | planned |
| Rename/delete/share via system actions with confirmation | v1 | planned |
| SD card / USB-OTG browsing | v1 | planned |
| Storage helper (largest files, duplicates, crop-map cache cleanup) | later | planned |
| Hidden/private folder with PIN/fingerprint | later | planned |
| Home-screen widget (continue watching) | later | planned |

## UI and Liquid Glass

| Feature | Scope | Status |
|---|---|---|
| Four-tab floating pill navigation (Home · Movies · Reels · Folders) | MVP | done (checked on API 28 emulator) |
| Liquid Glass material via Backdrop library on nav, player pills, sheets, toggles, sliders | MVP | done on API 28 emulator with limits: Android 9 has no RenderEffect, so Backdrop blur (API 31+) and refraction (API 33+) do not draw; glass shows tint, highlight and shadow. Not checked on Android 12+ yet |
| Settings Liquid Glass on/off toggle; never auto-off; same layout both states | MVP | done (toggle flips material and persists across restart, checked on API 28 emulator) |
| All 14 elements from `ELEMENTS.md` as shared glass-aware components | MVP | building (nav, player pills, play/pause, seek bar, edge indicator, bottom sheet, toggle, slider, buttons, badges, toast, progress line exist; search field added in the Subtitles sheet in Phase 6; mini-player not built) |
| Bottom sheets for all options (no dialogs), spring motion, pill toasts | MVP | done (sheets with drag/tap-outside dismiss, pill toast for subtitle added, checked on emulator) |
| Light/dark themes (system default), cool palette, deep teal accent | MVP | building (light theme checked; dark theme code exists, not viewed; theme switch exists in Settings) |
| Accent colour picker, pure-black AMOLED theme | later | planned |
| Skeleton loading, shared-element card→player opening, mini-player morph | v1 | planned |
| Accessibility: large targets, TalkBack labels, reduced motion | v1 | planned |
| First run: one welcome screen, one permission ask, 10s demo, no sign-up | v1 | planned |

## Trust and platform

| Feature | Scope | Status |
|---|---|---|
| Fully offline core, no account, no ads in player, on-device analysis | MVP | done — core works offline; no account, no ads, no analytics. The debug build now declares INTERNET only for optional online subtitle search (MySubs.org) on explicit user action; nothing is sent unless the user taps Search
| Settings backup/export | later | planned |
| Network streams (URL, SMB/DLNA), cast to TV | later | planned |
| On-device auto-subtitles for movies without subtitles | later | planned |
| Watch statistics (portrait vs landscape time) | later | planned |
| iPhone version after Android proves the concept | later | planned |
