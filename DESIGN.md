# Cine Portrait — Design Document

> **सिने पोर्ट्रेट** — Watch movies in portrait.
> A mobile video player for downloaded movies that plays landscape films
> full-screen in portrait, like Reels, with smart reframing that follows the
> character who is speaking.

- **Platform order:** Android first, iPhone later
- **Status:** Concept / pre-build. Nothing in this document is built or verified yet.

---

## 1. The idea

People hold their phones in portrait and already watch Reels that way, but a
downloaded movie forces them to rotate the phone into landscape. Cine Portrait
changes that trend: open a movie, it plays full-screen in portrait, and the
visible crop automatically follows the speaking character. When another
character starts speaking, the frame glides to them. When the scene changes,
the frame re-centres on the new scene. The user touches nothing.

**Main feature:** Smart Reframe (Auto Director) — portrait playback that keeps
the current speaker on screen.

**Hard constraint:** It must run well on small, low-power, low-budget phones.
Every design and engineering choice is judged against that first.

**Honest limit:** Cropping 16:9 to 9:16 keeps roughly one third of the width,
so a 1080p movie looks softer in portrait; 4K sources stay sharp. On small
phones this is barely noticeable. The app never hides this — it offers a
one-tap return to full landscape at any moment.

---

## 2. Design direction

The UI direction is clean, calm and minimal: generous whitespace, soft
rounded surfaces, friendly type, nothing cluttered, with its own identity
built on these principles:

1. **Content first.** The movie/library fills the screen; chrome floats above
   it and disappears. No toolbars competing with the picture.
2. **One thing per screen.** Library, Player, Settings. Sheets slide up for
   choices (audio, subtitles, reframe mode) instead of new pages.
3. **Soft and rounded.** Large corner radii (20–28dp cards, pill buttons),
   soft shadows, no hard borders.
4. **Calm colour.** Cool neutral background, near-black text, one accent
   colour used sparingly for the primary action and progress.
5. **Big touch targets, few words.** Icons with short labels; usable one-handed
   in portrait — that is the whole point of the app.
6. **Light and dark.** Dark is the cinema default; light theme matches the
   calm, airy library feel. Follows system by default.
7. **Motion is gentle.** Sheets ease up, the reframe crop glides (never jumps),
   controls fade rather than snap.

### Visual tokens (starting point, to refine in mockups)

| Token | Light | Dark |
|---|---|---|
| Background | `#FFFFFF` white / light cool grey | `#101012` near-black |
| Surface / card | `#FFFFFF` | `#1C1C1F` |
| Primary text | `#1A1A1C` | `#F2F5F5` |
| Secondary text | `#5D686C` | `#9AA6A8` |
| Accent | deep teal `#0F766E` | `#2BB3A3` |
| Radius | cards 24dp, sheets 28dp top, buttons pill | same |
| Type | Rounded, friendly sans (e.g. Nunito / system rounded); big titles, short labels | same |
| Spacing | 8dp grid, generous 20–24dp screen padding | same |

Accent colour and cool neutral tokens were fixed on 2026-12-16 for the
Phase 1 build (see `DECISIONS.md`): deep teal accent, cool greys only,
no yellow/orange/warm palette. Open decision remaining: final app icon.

### App icon direction

A portrait phone outline with a film frame / play triangle inside, one
character silhouette centred in the crop. Simple, readable at small size,
no text in the icon.

---

## 3. Screens

### 3.1 Library (home)
- Greeting-style header: "Cine Portrait" + search icon.
- **Continue watching** row: large rounded cards with poster/thumbnail,
  progress bar, time left. One tap resumes exactly where playback stopped.
- **All videos** grid/list toggle: thumbnail, title, duration, resolution
  badge (720p/1080p/4K), dual-audio / subtitle badges when present.
- Sort (recent, name, size, duration) and folder view.
- Empty state: friendly illustration + "Allow access to your videos" button.
- Bottom navigation (pill, floating): Home · Movies · Reels · Folders.
  Settings sits behind a gear icon in the Home header, not a fifth tab.

### 3.2 Player (portrait, the hero screen)
- Full-screen portrait video, no visible chrome until tap.
- Tap: minimal overlay fades in — title top, play/pause centre, seek bar with
  time, and a small row of pill buttons: **Reframe · Audio · Subtitles · More**.
- **Reframe button** shows current mode and cycles/opens a sheet:
  Speaker (default) · Face · Centre · Manual · Off (full landscape fit).
- A subtle "following" indicator is *optional* and off by default — the magic
  should feel invisible.
- Rotate prompt never appears; landscape is a choice in the More sheet.

### 3.3 Sheets (slide-up, rounded)
- **Audio:** list of audio tracks with language labels (dual audio), plus
  audio delay slider.
- **Subtitles:** embedded tracks, add from file, **search online** (free
  open-source subtitle sources), style (size, colour, background), delay sync,
  dual subtitles (two languages at once) as a later feature.
- **Reframe:** mode, follow strength (gentle ↔ tight), look-ahead scan toggle,
  "re-scan this movie" action.
- **More:** speed, sleep timer, A–B repeat, screenshot, lock screen, PiP,
  background audio, aspect/crop manual adjust.

### 3.4 Settings
- Theme, default reframe mode, gesture toggles, subtitle defaults,
  battery-saver analysis, storage used by crop maps, about/privacy.
- Privacy line stated plainly: analysis happens on the phone; no account,
  no upload of movies.

### 3.5 First run
- One calm welcome screen, one permission ask (video access), one 10-second
  demo clip showing Speaker mode switching between two characters. No sign-up.

---

## 4. Gestures

| Gesture | Action |
|---|---|
| Double-tap left / right | Back / forward 10s (adjustable), with ripple + seconds label |
| Pinch | Zoom in/out; in Manual mode, drag to position the crop |
| Swipe left/right | Seek with time preview |
| Swipe up/down (right side) | Volume |
| Swipe up/down (left side) | Brightness |
| Long-press | 2× speed while held |
| Single tap | Show/hide controls |
| Swipe down on player | Minimise to library, keep playing (mini-player pill) |

Every gesture can be turned off in Settings; screen-lock mode disables all
touch (for kids / pocket).

---

## 5. Feature list

### 5.1 Core — the reason the app exists
- [ ] **Smart Reframe / Auto Director:** portrait full-screen playback of
      landscape movies; crop follows the speaking character and switches
      smoothly when dialogue changes; re-centres on scene cuts.
- [ ] Reframe modes: Speaker, Face, Centre, Manual, Off.
- [ ] Follow-strength control (how tight/loose the crop sits on the speaker).
- [ ] Look-ahead scan: analyse a few seconds ahead (or pre-scan the movie)
      and cache a **crop map** per movie, so replay costs almost no battery.
- [ ] Fallbacks: no face → largest/moving subject → centre crop; wide shots
      ease out to a looser crop instead of cutting people off.
- [ ] One-tap landscape escape at any time.

### 5.2 Player essentials (MX Player / VLC class)
- [ ] Wide format/codec support via hardware decoding first (MP4, MKV, AVI,
      MOV, WebM; H.264/H.265/AV1 where the phone supports it).
- [ ] Dual-audio track selection with language labels.
- [ ] Subtitles: embedded tracks, external file add, **online subtitle search**
      from free/open sources, size/colour/background styling, delay sync.
- [ ] Pinch-to-zoom, double-tap seek, swipe seek/volume/brightness.
- [ ] Playback speed 0.25×–3×, long-press 2×.
- [ ] Resume playback per movie; continue-watching row.
- [ ] Seek-bar thumbnail previews.
- [ ] A–B repeat, sleep timer, bookmarks.
- [ ] Screenshot capture; short clip/GIF export (later).
- [ ] Background audio play, picture-in-picture, mini-player.
- [ ] Screen lock (touch lock), kids-safe.
- [ ] Audio boost + simple equaliser; night mode (dynamic range compression
      so dialogue is clear at low volume — pairs well with Speaker mode).
- [ ] Chapter support where the file has chapters.

### 5.3 Library
- [ ] Auto-scan device videos, folder view, search, sort, filter by
      resolution/duration.
- [ ] Posters/thumbnails generated on-device; recent & favourites.
- [ ] File info (size, codec, tracks) in a clean sheet.
- [ ] Rename/delete/share via system actions (with confirmation).
- [ ] Private/hidden folder with PIN (later).

### 5.4 Smart extras (differentiators, later)
- [ ] **Two-speaker split:** when two characters talk face-to-face, optionally
      stack both in portrait (top/bottom) instead of switching.
- [ ] Dialogue-boost: lift voices over background music automatically.
- [ ] Auto subtitle generation on-device for movies with no subtitles
      (heavy — only if a light model proves viable on low-end phones).
- [ ] "Reel mode": jump between dialogue scenes like short clips.
- [ ] Watch statistics: time watched in portrait vs landscape.
- [ ] Network streams: play from URL / home network (SMB/DLNA) — later.
- [ ] Cast to TV — later, and only if it stays simple.

### 5.5 Trust & platform
- [ ] Fully offline core: no account, no ads in the player, analysis on-device.
- [ ] Battery-saver analysis mode (fewer detections per second).
- [ ] Accessibility: large touch targets, subtitle styling, TalkBack labels,
      reduced-motion option for crop gliding.
- [ ] iPhone version after Android proves the concept.

---

## 6. How Smart Reframe works (implementation sketch)

1. **Decode:** Kotlin + Media3/ExoPlayer; hardware decoding; the decoded
   frame goes to a GPU surface where the portrait crop is applied as a
   shader/transform — cropping itself is nearly free.
2. **Detect:** a light face model (ML Kit / MediaPipe BlazeFace class) runs on
   downscaled frames (~320px) at 3–5 fps, not on every frame.
3. **Pick the speaker:** score each face by mouth movement matched against
   voice activity in the audio; the best match is the speaker. Hysteresis
   prevents flickering between two faces during fast dialogue.
4. **Move like a camera operator:** the crop centre eases toward the speaker
   with capped speed and smoothing; scene-cut detection resets framing
   instantly at cuts (where a jump is invisible anyway).
5. **Cache:** store the crop path (timestamp → crop centre/zoom) per movie.
   Second viewing replays the map with no detection at all.
6. **Low-end budget:** detection is the only real cost, so it is sampled,
   downscaled, pausable (battery saver), and skipped entirely when a crop
   map exists.

### Build order
1. Player + library + portrait centre-crop + gestures (usable app).
2. Face-follow crop with smoothing.
3. Speaker detection (mouth + voice) + scene cuts + crop-map cache.
4. Audio/subtitle tracks, online subtitle search, styling/sync.
5. Polish: PiP, background audio, equaliser, night mode, split view.

---

## 7. Open decisions

- Accent colour and final icon.
- App name spelling on the store: "Cine Portrait" (working name). Checked 2026-12-16: no exact "Cine Portrait" app found on
  Google Play in web search, but the "Cine…" player space is crowded
  (CinePlayer, Cine Player, CineTape, CineFlix, etc.), so the store title
  should carry the differentiator, e.g. "Cine Portrait: Portrait Movie
  Player". Search absence is not a trademark clearance — re-check in Play
  Console at listing time.
- Free vs paid vs free-with-premium (e.g. Speaker mode free, extras premium).
- Subtitle source: which free/open service, its API key and terms.
- Minimum Android version / lowest phone to support (sets the performance bar).

---

*This document records the Cine Portrait concept and feature plan. It is a
plan, not a claim that any part is built.*

---

## 8. Interaction & motion design

Rule: tapping any option must never open in an old-fashioned style.
No dated pop-up dialogs, no abrupt page jumps, no tiny list rows. Everything
opens the modern way:

- **Bottom sheets, not dialogs.** Audio, subtitles, reframe mode, file info,
  more-options — all slide up as rounded sheets (28dp top corners) with a
  small drag handle. Drag down or tap outside to dismiss. The movie keeps
  playing, slightly dimmed behind the sheet.
- **Spring motion.** Sheets and cards move with a soft spring ease
  (~250–350ms), never linear, never instant. On low-end phones the same
  motion runs with simpler shadows so it stays at 60fps; reduced-motion
  setting turns it into a gentle fade.
- **Shared-element opening.** Tapping a movie card expands its thumbnail
  smoothly into the full-screen player — the picture grows from the card
  instead of a new screen snapping in. Closing shrinks it back into place.
- **Mini-player morph.** Swiping the player down shrinks it into a floating
  pill above the bottom navigation; tapping the pill grows it back. Playback
  never stops during the morph.
- **Touch feedback everywhere.** Soft ripple on cards/buttons, a light haptic
  tick on double-tap seek, pinch zoom, sheet open, and toggle switches.
- **Long-press menus.** Long-pressing a movie lifts the card slightly and
  shows a floating rounded menu (Play, Resume, Info, Rename, Delete) — not a
  plain system list.
- **Swipe actions.** In the library list, swipe a row to reveal pill actions
  (favourite, delete) with colour and icon, springing back if released early.
- **Seek preview.** Dragging the seek bar shows a floating thumbnail + time
  above the thumb; double-tap shows a soft ripple with "+10s" / "−10s".
- **Controls fade, never pop.** Player overlay fades in/out over ~200ms and
  auto-hides after 3 seconds; the seek bar is a thick rounded track with a
  large thumb, easy to grab one-handed.
- **Skeleton loading.** Library shows soft grey rounded placeholders while
  scanning — never a spinning wheel on a blank screen.
- **Pill toasts.** Confirmations ("Subtitle added", "Crop map saved") appear
  as a small floating pill at the bottom and fade away; no blocking alerts
  except for destructive actions (delete), which use a rounded sheet with a
  clear red pill button.
- **Toggles & sliders** are large, rounded, and animated; selected options in
  a sheet get an accent-tinted background and a check, so the current choice
  is obvious at a glance.
- **Orientation behaviour.** Portrait is home. Rotating to landscape is
  allowed but never forced; returning to portrait restores Smart Reframe
  exactly where it was.

## 9. More feature ideas, in detail

Guardrail: minimal UI and low-end performance come first. New features hide
behind sheets and settings (progressive disclosure) so the player stays calm.

### Playback comfort
- **Smart resume recap:** resuming a movie replays the last ~10 seconds with a
  small "previously" fade, so the viewer remembers the scene.
- **Skip intro / recap button:** appears when a long intro is detected or
  marked; one tap jumps past it. Manual marking per series/movie.
- **Auto scene chapters:** scene-cut detection already runs for reframing —
  reuse it to offer a chapter strip of scene thumbnails for fast jumping.
- **Frame-by-frame** stepping while paused (for screenshots), and
  **screenshot** saved without player controls.
- **Queue / playlist:** play a folder in order, shuffle for music videos,
  "play next" from long-press menu.
- **Audio-only mode:** screen off / poster shown, for songs and dialogues;
  lock-screen and notification controls, headset-button support.
- **Auto-pause** when headphones unplug or a call comes in; auto-resume after.

### Picture & sound
- **Light sharpening / upscale** toggle for cropped portrait playback,
  tuned to stay cheap on low-end GPUs; off by default on weak phones.
- **Colour presets:** Natural, Vivid, Cinema, Night (dimmer, warmer).
- **Dialogue boost + night mode** (see §5.2) with one-tap presets:
  Normal · Dialogue · Night · Bass.
- **Per-movie memory:** the app remembers audio track, subtitle, speed,
  reframe mode and zoom for each movie separately.

### Subtitles, deeper
- **Dual subtitles** (two languages stacked) for language learning.
- **Tap-a-word dictionary** on subtitles (later, needs a dictionary source).
- **Subtitle translation** of an existing track, on-device where feasible.
- **Offline subtitle packs** so search results can be kept for travel.

### Library & files
- **SD card / USB-OTG** browsing for movies on external storage.
- **Storage helper:** largest files, duplicates, and crop-map cache size with
  one-tap cleanup.
- **Hidden/private folder** with PIN or fingerprint.
- **Settings backup/export** so preferences survive a phone change.

### Personalisation
- **Accent colour picker** and theme (light/dark/system); optional pure-black
  AMOLED theme that also saves battery.
- **Custom gesture mapping** (e.g. double-tap = 10s/30s, swipe actions).
- **Home-screen widget:** continue watching, one tap to resume.

### Later / only if it stays simple
- Watch-together sync for two phones on the same Wi-Fi.
- Network playback (URL, SMB/DLNA home server) and cast to TV.
- On-device auto-subtitles for movies that have none.
- Foldable/tablet layout reusing the same sheets and cards.

---

## 10. Playback engine & reliability plan

Concern: on small phones MKV files often do not play, and sometimes
after pausing, pressing play again gives sound only with no picture. This
section is the plan to tackle both.

### 10.1 Why MKV "doesn't play" — container vs codec
MKV is only a box. What matters is the codec inside it:
- Video: H.264 (plays almost everywhere), H.265/HEVC 8-bit (most phones),
  HEVC 10-bit / HDR (many low-end phones cannot), AV1 (newer phones only),
  old MPEG-4/DivX (rarely hardware-supported).
- Audio: AAC/MP3 (fine), AC3/E-AC3 (some phones), DTS (often unsupported —
  this is the classic "picture but no sound" or refused file).
- Also: very high bitrate, 4K on a 1080p-class decoder, unusual frame rates.

So the fix is never "support MKV" — it is "know exactly what is inside each
file and what this specific phone can decode, before pressing play."

### 10.2 Engine choice
| Option | Strengths | Weaknesses | Verdict |
|---|---|---|---|
| **Media3 / ExoPlayer** (Google) | Hardware decoding, smooth, small, dual audio + subtitle tracks, PiP, maintained | Codec range limited to what the phone + extensions provide | **Primary engine** |
| Media3 **FFmpeg decoder extension** | Adds software decoding for audio codecs phones lack (e.g. DTS/AC3 class), can assist some video | Bigger app size, licensing care (LGPL), software video decode drains battery | **Add for audio first**, selective video fallback |
| **libmpv** | Extremely wide codec support, great quality/scaling | Heavier, more integration work, size | Keep as plan B if Media3+FFmpeg proves insufficient |
| **libVLC** | Plays nearly anything | Large, UI/control integration is clunkier, licensing (LGPL) | Not first choice |

**Chosen path: Media3/ExoPlayer + FFmpeg audio decoding, hardware video
first, software video only as a guarded fallback.** App bundles / ABI splits
keep the download small on low-end phones; only needed FFmpeg decoders are
compiled in, and licensing is checked before release.

### 10.3 Pre-flight check (before play)
1. **Probe the file** when it enters the library: container, video codec,
   profile/level, bit depth, resolution, fps, bitrate, audio codecs,
   subtitle tracks. Cache this metadata.
2. **Ask the phone** what it can decode (Android `MediaCodecList`): codec,
   max resolution/fps, profiles.
3. **Badge in the library**, in plain language: "Plays smoothly",
   "May use more battery", or "Sound only on this phone" — shown *before*
   the user taps, never as a surprise error after.
4. **Decision tree on play:**
   - Hardware video + supported audio → normal path (fast, cool, reframe on).
   - Hardware video + unsupported audio → FFmpeg software audio only;
     picture stays hardware-accelerated.
   - Unsupported video → software decode with guardrails: cap output
     resolution, allow frame dropping, reduce/pause reframe analysis, warn
     about battery/heat, offer "convert a copy" as a later feature.
   - Truly impossible → honest message with the exact reason (codec name),
     not a generic "cannot play".

### 10.4 The pause → sound-only bug, and the watchdog
Causes: the video surface is destroyed while paused/backgrounded and not
recreated; the hardware decoder is released by the system under memory
pressure; a seek lands between keyframes and the decoder never recovers;
timestamps desync so audio runs ahead of a frozen picture.

Plan:
- Correct surface lifecycle: keep/reattach the surface across pause, mini-
  player, PiP and rotation; never release the decoder on a simple pause.
- On resume, verify the first video frame actually renders.
- **Watchdog:** if audio position advances but no new video frame has
  rendered for ~1.5 seconds, auto-recover in steps without losing position:
  1. flush the decoder and seek to the nearest keyframe;
  2. recreate the surface and reattach;
  3. switch to the fallback decoder (software) for that file and remember
     the choice for next time.
- The user sees at most a brief buffering shimmer — never a black screen
  with sound and no explanation.
- Every recovery is logged locally (codec, phone model, step that worked)
  so problem files/phones can be diagnosed from real reports.

### 10.5 Testing matrix (non-negotiable)
- Sample files: MKV/MP4 with H.264, HEVC 8/10-bit, AV1, DTS/AC3/AAC audio,
  dual audio, embedded subtitles, 720p–4K, high bitrate.
- Phones: at least one genuinely low-end device (2–3 GB RAM class), one
  mid-range, one flagship; old and new Android versions.
- Scenarios: pause/resume, background/foreground, call interruption,
  headphone unplug, rotate, PiP, seek-heavy scrubbing, low battery,
  low storage, SD-card files.
- Release rule: no build ships if pause→resume or MKV samples fail on the
  low-end test phone.

---

## 11. Home, folders, import & portrait Reels feed

Concept: when the app opens it should
look like a clean file manager, but showing **only the folders that actually
contain videos** — no empty folders, no clutter. The user opens a folder and
plays a video. Landscape (16:9) videos can be **imported** into Cine
Portrait, and the app keeps them organised itself. Portrait videos
downloaded from Instagram / Facebook / TikTok (Reels and similar) should have
their **own separate list**, because watching downloaded Reels in the gallery
is not enjoyable. That portrait list should play like TikTok/Reels: swipe up
for the next video.

### Recommendation: yes — with three guardrails

This is a strong concept because it makes Cine Portrait the one place for
*all* downloaded video, not only movies: landscape films get Smart Reframe,
portrait clips get a proper full-screen feed. That widens daily use (Reels
are opened every day; movies are not) without changing the main feature.

Guardrails, so it does not hurt the movie experience or low-end phones:

1. **Swipe-up belongs only to the Reels feed, never to the movie player.**
   In a movie, vertical swipes already mean volume/brightness and an
   accidental swipe must never throw the viewer out of the film. In the
   Reels feed, swipe up = next, swipe down = previous, exactly like TikTok.
2. **Import means reference, not a second copy.** Importing a 2 GB movie by
   copying it doubles storage and will anger low-storage users. Default:
   the app remembers the file where it is (with permission) and organises it
   in its own library; "Copy into Cine Portrait" is an explicit option for
   people who want the file kept inside the app. If the original file is
   deleted/moved, the library card says so honestly and offers relink.
3. **Auto-classify, user can correct.** A video is sorted by shape and
   length: landscape + long → Movies; portrait + short → Reels; anything
   else → Folders/All. Source folders from known apps (Instagram, TikTok,
   Facebook downloads) hint the Reels bucket. Long-press → "Move to Movies /
   Move to Reels" overrides the guess, and the app remembers the choice.
   Camera videos must not flood the Reels feed by default: only downloaded/
   imported portrait clips, plus folders the user opts in.

### Proposed home structure (2027-clean, still minimal)

Bottom pill navigation, four tabs at most:

- **Home** — Continue watching (movies first), then "New in Reels" strip,
  then recent folders. One calm screen, no file-manager clutter.
- **Movies** — imported + detected landscape videos as poster cards with
  compatibility badges; Smart Reframe is the default play mode.
- **Reels** — full-screen portrait feed of downloaded portrait clips,
  swipe up/down, tap to pause, long-press for options (share, delete,
  move to Movies, playback speed). Loop short clips; show a slim progress
  line; no like/comment buttons — it is a player, not a social app.
- **Folders** — the file-manager view: only folders containing videos,
  each with thumbnail, video count and total size; tap to open its videos.
  This is also where SD card / USB-OTG folders appear.

Settings stays behind the profile/settings icon, not a bottom tab, to keep
four tabs. First run asks once for video access, scans, and lands on Home
with Continue watching empty-state replaced by the folder list — so the
first screen is useful even before any import.

### What not to do

- Do not autoplay the Reels feed on app open; Home first, Reels on tap
  (battery, data of attention, and movie users would hate it).
- Do not mix portrait clips into the Movies grid or landscape films into
  the Reels feed; the separation is the point.
- Do not copy files silently on import (storage), and do not require an
  account or cloud for organisation — all on-device.
- Do not add social features (likes, comments, following) to the Reels
  feed; keep it a fast local player. Share uses the system share sheet.
- Keep preloading in the Reels feed to the next clip only, at low
  resolution thumbnails, so low-end phones stay smooth; pause decoding
  for off-screen clips completely.

### Build order addition

After §6 step 1 (player + library): folders-with-videos view and import
(reference-based) come with the library; Movies/Reels auto-classification
next; the swipe Reels feed after the portrait player is solid, reusing the
same player core with a vertical pager. Smart Reframe remains the headline
feature in store listing and onboarding; Reels feed is the daily-habit
supporting feature.

---

## 12. Liquid Glass UI layer

Reference library: **Backdrop** by Kyant0 —
https://github.com/Kyant0/AndroidLiquidGlass (Apache-2.0, Compose
Multiplatform), documentation https://kyant.gitbook.io/backdrop,
Maven: `io.github.kyant0:backdrop:<version>`. It draws a copy of the
background into the foreground with effects, enabling a liquid-glass look.
It ships no high-level components; example components in the repo include
LiquidButton, LiquidToggle, LiquidSlider and LiquidBottomTabs. Tutorials
cover glass bottom bar (including an interactive variant), glass bottom
sheet, glass slider and smoother rounded corners.

Where Cine Portrait uses it:
- **Floating bottom navigation** as liquid glass over the library/Reels
  feed (LiquidBottomTabs pattern) — content scrolls underneath, visible
  through the glass.
- **Player controls and pill buttons** (Reframe · Audio · Subtitles · More)
  as glass over the movie.
- **Bottom sheets** (audio, subtitles, reframe, more) as glass sheets.
- **Toggles and sliders** in settings/player using the glass toggle/slider
  patterns.

Guardrails for low-end phones:
- Glass effects are GPU work, but the effect is **never turned off
  automatically** on small/weak phones. Every user gets to experience it,
  even if their phone is slower. Instead, Settings has a clear
  **Liquid Glass on/off toggle**; turning it off switches to simple
  translucent/frosted surfaces with the same layout. The choice is the
  user's, never the app's.
- Never apply backdrop blur over the playing movie at full screen; glass
  is for small floating surfaces (nav bar, pills, sheets) only.
- Pin the library version, check its minimum Android/Compose requirements
  against the low-end target before committing, and keep the Settings-off path
  tested on the low-end test phone.
