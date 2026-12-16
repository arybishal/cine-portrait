---
name: library-and-reels
description: Cine Portrait library behaviour — folder scanning (only folders with videos), import by reference, Movies/Reels auto-classification, and the swipe-up portrait Reels feed. Use for library, folders, import, classification, or Reels feed work.
---

# Library & Reels

Read `../../DESIGN.md` §3.1, §5.3, §11 and `../../ARCHITECTURE.md`
first. Tabs: Home · Movies · Reels · Folders.

## Folder scanning

- Scan device media for videos; group by containing folder; show
  **only folders that actually contain videos** — no empty folders,
  no clutter. Each folder row: thumbnail, name, video count, total
  size.
- Include SD card / USB-OTG volumes when present and permitted.
- Probe each file on entry (container, codecs, resolution, duration,
  tracks) and cache metadata for badges, classification and the
  playback pre-flight check.
- Skeleton placeholders while scanning; never a blank screen with a
  spinner. First run: one permission ask; denial handled gracefully
  with a useful empty state.

## Import by reference

- Importing a landscape video records a durable reference (URI +
  permission) and probed metadata. **No bytes are copied** by
  default; "Copy into Cine Portrait" is an explicit option.
- If a referenced file is moved/deleted, the card says so honestly
  and offers relink or remove. Never show a broken card as playable.
- Import never requires an account or cloud; organisation is
  on-device only.

## Classification (Movies / Reels / Folders)

- Heuristics: landscape + long → Movies; portrait + short → Reels;
  anything else → Folders/All. Known download folders (Instagram,
  TikTok, Facebook) hint Reels.
- **Camera videos must not flood Reels:** only downloaded/imported
  portrait clips by default, plus folders the user opts in.
- Long-press → "Move to Movies / Move to Reels" overrides the guess;
  overrides are stored and always win.
- Never mix portrait clips into the Movies grid or landscape films
  into the Reels feed; the separation is the point.

## Home and Movies

- Home: Continue watching (progress, time left, one-tap resume),
  then "New in Reels" strip, then recent folders.
- Movies: poster cards with duration and badges (resolution,
  dual-audio, subtitles, compatibility). Search, sort
  (recent/name/size/duration), grid/list toggle.
- Long-press lifts a card with a floating menu (Play, Resume, Info,
  Rename, Delete); swipe actions in list view; destructive actions
  confirm in a rounded sheet.

## Reels feed

- Full-screen portrait pager: swipe up = next, down = previous,
  tap = pause/play, long-press = options (share via system sheet,
  delete, move to Movies, speed). Short clips loop; slim progress
  line. **No like/comment/follow buttons** — a player, not a social
  app.
- **Swipe-up exists only here.** The movie player never uses
  swipe-to-next; its vertical swipes are volume/brightness.
- Reels never autoplays on app open; Home is the landing screen.
- Low-end budget: preload the next clip only, low-resolution
  thumbnails for neighbours, decoding fully paused off-screen.

## Verification

Test with the library cases in `../../TESTING.md`: folder counts,
import storage unchanged, moved-file relink, classification and
overrides, Reels paging smoothness and off-screen decoding on the
low-end phone. Record device and files; update `../../FEATURES.md`
only with evidence.
