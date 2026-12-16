# Cine Portrait — Changelog

Version history from first build. Entries are added when a build
exists; planned work belongs in `ROADMAP.md` and `FEATURES.md`, not
here. Dates are release dates; "verified" claims name the device.

## Unreleased — 1.0.0 (Phase 7 release prep)

Phase 7 release preparation: signed release build (versionCode 7,
versionName 1.0.0), Play Store listing titled "Cine Portrait: Portrait
Movie Player", screenshots from the real app, privacy policy from
PRIVACY.md, minimal permissions with plain explanations, and the release
checklist in store/release-checklist.md. No upload made.

- Signed release AAB: app/build/outputs/bundle/release/app-release.aab
  (30.0 MB), signed with v2 scheme.
- Signed release APK: app/build/outputs/apk/release/app-release.apk
  (59.3 MB), signature verified with apksigner.
- Release signing key stored outside the repo at
  ~/.keystores/cine-portrait/ (gitignored keystore.properties wires it
  into Gradle).
- Listing copy, screenshots (5), privacy policy HTML and permission
  explanations prepared under store/.
- TESTING.md release rule (pause→resume and MKV on a low-end phone) is
  NOT met: only an Android 9 (API 28) emulator with 8 GB RAM is
  available; no real low-end phone was used.

## Unreleased — 0.6.0-debug (Phase 6 player extras)

Phase 6 player features: dual-audio selection kept per movie, embedded and
external subtitles, online subtitle search (MySubs.org), subtitle styling and
delay sync, speed 0.25×–3× with long-press 2×, sleep timer, A–B repeat,
Picture-in-picture, background audio and per-movie memory. All new UI is in
the existing bottom sheets (Subtitles, More). Builds with
`./gradlew assembleDebug`; `./gradlew testDebugUnitTest` passes 60 tests
(11 new: A–B repeat, sleep timer, SRT/VTT parser, delay, memory codec).

Checked on 2026-12-16 on the **Android 9 (API 28) emulator** (OPPO PJJ110
image, x86_64, 8 GB RAM, software H.264 decoder) with a generated clip
`phase6_multi.mp4` (320x180, 24 fps, 20 s, H.264 baseline, two AAC tracks
English/Hindi, embedded mov_text subtitle at 2–5 s and 8–11 s) and an
external SRT `phase6_ext.srt` (1–4 s and 12–15 s):

- Dual audio: Audio sheet listed English and Hindi; selecting Hindi logged
  `audioSelect ... label=Hindi` and the check mark moved; restored after
  restart (`tracksRestored ... audio=Hindi`).
- Embedded subtitles: selecting English showed "Embedded line one" at
  pos 2040 ms and cleared at 5056 ms, "Embedded line two" at 8045 ms and
  cleared at 11026 ms (delay 0).
- External subtitles: `phase6_ext.srt` picked through the system file picker
  was copied to app storage, parsed (2 cues) and shown as an app overlay:
  "External cue one" at 1058 ms, cleared at 4059 ms.
- Online search: Subtitles sheet → Search online → query "inception" →
  Inception (2010), 78 subtitles; title tap listed 50 entries; English
  `inception.en.10977.srt` downloaded (1583 cues, 118 KB) and applied.
  Only the search text is sent; no key, no account.
- Styling: Teal + Large + background box shown on screen (screenshot);
  size slider, colour pills and background toggle are in the Subtitles
  sheet and saved in SettingsStore.
- Delay: embedded +1.5 s showed cues at 4038 ms and 10299 ms (originally
  2.0 s and 8.0 s) and cleared at 6529 ms and 12784 ms; external −1.0 s
  showed at 0 ms and cleared at 3028 ms (originally 1.0–4.0 s).
- Speed: presets 0.25/0.5/1/1.5/2/3× and slider 0.25–3×; 1.5× selected
  (`speedSet value=1.5`). Long-press 2×: holding a finger still for 550 ms
  logged `hold2x on speed=1.5`, release logged `hold2x off restored=1.5`.
- A–B repeat: A at 3871 ms, B at 9631 ms; looped twice
  (`abLoop posMs=10166 -> 3871ms`, `abLoop posMs=10132 -> 3871ms`).
- Sleep timer: 10 min set showed "9:59 left" in the sheet and a badge on
  the player; End of movie cleared the timer when the clip ended
  (`sleepTimer endOfMovie reached`). Minute countdown expiry was not waited
  out on the device; it is covered by unit tests.
- Background audio: after Home, `background enter` logged at pos 2750 ms and
  the saved position advanced to 8188 ms over 5 s in background; on return
  the player was still playing at 0:12 with the external subtitle.
- PiP: More → Picture-in-picture logged `pipEnter entered=true`; the system
  reported picture-in-picture mode and the floating window showed the video
  frame over the launcher.
- Per-movie memory: after restart the player logged `memoryRestore ...
  speed=1.5 ... audio=2/0 ... ext=true delay=-1000` and `tracksRestored ...
  audio=Hindi text=external`; the clip resumed with 1.5× speed, Hindi audio,
  the external subtitle and −1.0 s delay.

Not verified / limits:
- No real phone and no low-end 2–3 GB test phone connected; the Phase 6 exit
  (full `TESTING.md` matrix on low-end, mid-range and flagship phones) is not
  met.
- Not built from the Phase 6 roadmap list: seek-bar thumbnails, chapters,
  bookmarks, screenshot, screen lock, mini-player.
- Negative subtitle delay on embedded tracks shows at original time (no
  early display); positive delay on embedded cues uses arrival time, so
  seeking into the middle of a cue can shorten it. External subtitles are
  parsed in-app (SRT/VTT); ASS/SSA styling is not rendered.
- Background audio has no foreground service or notification; long
  background playback and screen-off playback were not tested.
- The emulator's software decoder stalled on the generated clip and the
  existing watchdog fired at times ("Recovering picture…"); this is an
  emulator limit, not a Phase 6 feature.
- Reframe mode and zoom restore from per-movie memory were not checked by
  changing them; follow-strength drag, Manual drag and pinch zoom remain
  unchecked from earlier phases.
- The INTERNET permission is new in this build; `PRIVACY.md` and the in-app
  About text were updated.

## Unreleased — 0.5.0-debug (Phase 5 speaker follow)

Smart Reframe Speaker mode as the default, with mouth-movement × voice-activity
speaker scoring, hysteresis, crop-map replay and battery-saver analysis.
Builds with `./gradlew assembleDebug`; `./gradlew testDebugUnitTest` passes
(new tests cover voice activity, speaker hysteresis, blip rejection and the
speaker picker).

Checked on 2026-12-16 on the **Android 9 (API 28) emulator** (OPPO PJJ110
image, x86_64, 8 GB RAM, software H.264 decoder `OMX.google.h264.decoder`)
with a generated two-person dialogue clip `dialogue_tiny.mp4` (320x180,
24 fps, 20 s, AAC audio; single continuous shot, both faces visible; mouths
animate and audio gates alternate: woman 0.3–1.9, 2.35–3.8, 8.3–11.8,
16.3–19.8 s; man 4.3–7.8, 12.3–15.8 s; plus a 220 ms man blip 2.0–2.2 s):

- Speaker mode (default, `mode=SPEAKER`): voice activity came from the
decoded audio track (RMS tap, no permission), mouth movement from a
320 px wide sample (160x90 luma grid, 2x2 px cells, noise floor 0.06,
last 3 samples). Detected 2 faces on every sample, 4 samples/sec, avg 8–10 ms
per detection, ~1–4 ms frame grab.
- Crop path (crop map, 69 samples): starts at centre, glides to the woman
(x≈0.24), stays through the 220 ms blip at 2.0–2.2 s, then follows each
dialogue change: man (x≈0.76) after 4.3 s, woman after 8.3 s, man after
12.3 s, woman after 16.3 s. 4 speaker switches for 4 dialogue changes,
none for the blip. Switch decision about 0.5–1.1 s after the change,
then a capped-speed glide of about 1.0–1.5 s (no snaps; 0 scene cuts).
- Replay: second viewing loaded the saved map (`mapLoad ... entries=69
replay=true`), ran no live detection, and showed the same framing at
0:02, 0:07, 0:12 and 0:18.
- Battery-saver analysis toggle: 2 samples/s (28 samples over 20 s),
still 4 switches; CPU about 17% of one core vs about 21% live.
- CPU while playing the clip (app process, ~19 s window, 4 live and 4
replay runs): live average about 21.0% of one core (top 12–24%), replay
average about 18.6% (top 8–16%) — about 11% less. These are NOT
low-end phone numbers; the emulator's software H.264 decoder dominates,
and the voice-activity tap runs in both live and replay.
- Reframe sheet shows Speaker follow selected, follow strength, battery
saver toggle and the stats line (checked in a screenshot).

Not verified / limits:
- No real phone and no low-end 2–3 GB test phone connected; Phase 4 and
  Phase 5 exit criteria are not met until a low-end phone run is done.
- The dialogue clip is synthetic (still face photos with animated mouth
  ellipses and gated tones); it is not real recorded speech, lip-sync or
  noise. Real film dialogue is not tested.
- The emulator decoder watchdog fired near 0:18–0:19 of the clip in every
  run (step 1 keyframe flush recovered it). In one early run those seeks
  added jitter at the very end of the crop map; the final run with the
  longer mouth history ended stable, and the end still shows duplicate
  timestamps from the seeks. Needs a real-phone check.
- Look-ahead/pre-scan is optional in the skill and is not built.
- Follow-strength drag, Manual drag, pinch-zoom and the Speaker → Face
  switch with the same map were not checked on the emulator.
- Changes from earlier phases were not re-checked here.

## Unreleased — 0.4.0-debug (Phase 4 face-follow reframe)

Smart Reframe face-follow, crop-map cache and Settings cache cleanup.
Builds with `./gradlew assembleDebug`; `./gradlew testDebugUnitTest`
passes (40+ unit tests, including the new reframe tests).

Checked on 2026-12-16 on the **Android 9 (API 28) emulator** (OPPO
PJJ110 image, x86_64, 8 GB RAM, software H.264 decoder `OMX.google.h264.decoder`)
with test clip `facefollow_demo_tiny.mp4` (320x180, 12 fps, 24 s, no
audio; four 6 s scenes: woman face left, man face right, landscape,
two faces):

- Face follow: crop centred on the left face (x≈0.23) in scene 1, on
the right face (x≈0.76) in scene 2, centre fallback (x=0.50) on the
landscape scene, and the more central face (x≈0.29) in the two-face
scene. Crop glides with capped speed; scene cuts detected (2 in the
clip) and framing reset at the cut.
- Detection: 4 samples/sec on a 320 px downscaled frame, background
thread. Measured avg 6 ms per detection (FaceAnalyzer) + 1–3 ms frame
grab (TextureView.getBitmap). 99 samples over the 24 s clip.
- Crop map: saved after first full Face-mode viewing (3.6 KB, 99
samples, sorted path). Second viewing loaded the map (`replay=true`) and
ran no live detection. Settings shows "1 saved crop map · 3.6 KB" with
Clear.
- Emulator CPU while playing the 24 s clip (app process, 25 s window):
live detection 13.1% of one core average (top 20%), crop-map replay
11.1% average (top 16%). Most of this is the emulator's software H.264
decoder; these are NOT low-end phone numbers.
- Detector: platform `android.media.FaceDetector` (no new dependency,
fully offline, no model download).

Not verified / limits:
- No real phone and no low-end 2–3 GB test phone connected; the
performance budget is not yet proven. Re-run on the low-end phone
before marking Phase 4 exit met.
- The emulator's software decoder could not play 720p or 360p clips at
real time in this session (about 0.15× speed; audio playback also
stalled the media clock). The demo therefore uses the 320x180 silent
clip. This is an emulator limit, not measured on a phone.
- Pause→sound-only watchdog fired once per playback near 0:22 on the
emulator (step 1 keyframe flush recovered it). Needs a check on a real
phone.
- Manual drag, pinch-zoom pan bounds, follow-strength slider drag and
  moving-subject fallback were not checked on the emulator (unit tests
  cover the pure logic). Speaker mode is Phase 5 (see 0.5.0 above).
- Changes from earlier phases in this build (probe cache, preflight,
watchdog, Reels pager, import) were not re-checked here.

## Unreleased — 0.1.0-debug (Phase 1 skeleton)

First Android app module: Kotlin + Jetpack Compose, package
`app.cineportrait.player`, minSdk 26, targetSdk 36, compileSdk 37.2.
Builds with `./gradlew assembleDebug` (JDK 25, AGP 9.5.3, Gradle 9.6.0).

What exists and was checked on 2026-12-16 on an **Android 9 (API 28)
emulator** (Samsung G9650 image, 1080x1920) with generated test clips
(1280x720 H.264/AAC MP4 with 2 audio tracks + embedded subtitle,
720x1280 portrait clip, 640x360 short clip):

- Four tabs (Home · Movies · Reels · Folders) with floating pill
  bottom navigation. Settings behind the gear icon on Home.
- Library scan of device videos via MediaStore; Folders lists only
  folders that contain videos (an empty folder on disk was not listed).
- Home: Continue watching (with progress + time left), New in Reels,
  Recent folders. Movies: poster cards, duration, resolution badge.
  Reels: basic list of portrait clips (swipe feed is Phase 3).
- Media3 ExoPlayer player with custom TextureView portrait centre-crop
  (and Off / fit landscape), tap to show/hide controls (auto-hide 3 s),
  double-tap seek ±10 s, horizontal swipe seek, swipe volume
  (right side) / brightness (left side), pinch zoom code, seek bar,
  full-screen immersive mode, screen kept on while playing.
- Dual-audio track selection with language labels, embedded subtitle
  selection with on-screen subtitle text, Add from file (picker code
  exists, not checked).
- Resume position per movie saved and restored; Continue watching
  excludes items near the end.
- Liquid Glass via Backdrop 2.0.2 on the nav, player pills, sheets,
  toggles, sliders. Glass is ON by default; the Settings toggle
  switches material only, persists across restart, and is never
  turned off automatically. Glass OFF path also checked.

Not verified / limits:
- No real device and no low-end 2–3 GB test phone was used; only the
  emulator. No pause→resume or MKV matrix run (TESTING.md).
- On Android 9 Backdrop blur (needs API 31) and refraction (needs API
  33) do not draw; glass falls back to tint, highlight and shadow.
  Android 12+ glass was not checked.
- Pinch zoom and external subtitle file picker were not checked (no
  automated multi-touch/file picker test was run).
- Brightness swipe code was not checked separately from volume.
- Dark theme exists but was not viewed.
- Speaker/Face/Manual reframe modes, swipe Reels feed, import,
  pre-flight codec check, watchdog, search, mini-player are not built
  (planned in later phases).
- `./gradlew test` / `connectedAndroidTest` not run; no tests exist.

No release; debug build only.

## Early documentation phase

Concept and documentation phase: design, elements, architecture,
features, roadmap, decisions, testing, privacy and skill files,
plus screen mockups. No app build existed at that point.
