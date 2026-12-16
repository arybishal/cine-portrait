# Cine Portrait — Testing

Testing plan. Nothing is built yet, so nothing here has been run.
Results are recorded with device, file and build named — never
summarised as "works" without that evidence.

## Release rule (non-negotiable)

**No build ships if pause→resume or MKV samples fail on the low-end
test phone.** Performance claims require measurements on that phone.

## Test devices

| Class | Requirement | Purpose |
|---|---|---|
| Low-end | Genuinely low-end, 2–3 GB RAM class, small display | The hard constraint: playback, reframe, glass, Reels paging |
| Mid-range | Typical current mid-range Android | Mainstream behaviour |
| Flagship | Recent high-end Android | Ceiling check, HDR/AV1 paths |
| Old Android | Oldest supported Android version (once minimum is decided) | Permission model, decoder quirks |
| New Android | Latest Android version | Scoped storage, PiP, notification rules |

Record exact model, Android version and RAM for each device used.

## Test media matrix

Use only sample / Creative Commons clips (see `test-media/README.md`).
Cover containers × codecs, because "MKV doesn't play" is really a
codec problem:

- Containers: MKV, MP4, AVI, MOV, WebM.
- Video: H.264, H.265/HEVC 8-bit, HEVC 10-bit/HDR, AV1, old
  MPEG-4/DivX if obtainable legally.
- Audio: AAC, MP3, AC3, E-AC3, DTS; dual-audio files with labelled
  tracks; audio-delay cases.
- Subtitles: embedded tracks, external .srt/.ass, dual-language,
  out-of-sync subtitle for delay testing.
- Resolutions/bitrates: 720p, 1080p, 4K, high-bitrate, unusual frame
  rates.
- Shapes: 16:9 landscape movies, portrait clips (9:16 and taller),
  square, vertical camera video.
- Dialogue clips: two-person conversation (speaker switching), group
  scene, no-face scene, wide shot, fast cuts, dark scene.

For each file, expected behaviour per device class is written down
before testing (plays smoothly / more battery / sound only / honest
error with codec named), then compared with actual behaviour and the
library badge shown.

## Scenario checklist

Playback reliability:
- [ ] Play, pause, resume — picture returns every time (watchdog).
- [ ] Background/foreground, lock/unlock, PiP enter/exit, mini-player.
- [ ] Rotate portrait ↔ landscape and back; reframe state restored.
- [ ] Call interruption, headphone unplug (auto-pause), Bluetooth audio.
- [ ] Seek-heavy scrubbing, double-tap seek chains, speed changes.
- [ ] Low battery, low storage, SD-card and USB-OTG files.
- [ ] Unsupported codec file: honest message naming the codec, no
      black screen, no crash.
- [ ] DTS/AC3 audio file: FFmpeg audio path, picture stays hardware.

Smart Reframe:
- [ ] Single speaker stays framed; crop glides, never jumps.
- [ ] Two-person dialogue: switches on speaker change, no flicker.
- [ ] Scene cut: framing resets cleanly at the cut.
- [ ] No face / wide shot: fallback framing is sensible.
- [ ] Manual mode drag, pinch zoom, follow-strength extremes.
- [ ] Crop map: second viewing replays map, detection off; cache
      cleanup works; stale map after file replacement is detected.
- [ ] Battery-saver analysis mode still frames acceptably.

Library / import / Reels:
- [ ] Folders shows only folders with videos; counts/sizes correct.
- [ ] Import large movie: storage unchanged (reference, not copy).
- [ ] Move/delete imported file: honest missing state + relink works.
- [ ] Classification: landscape→Movies, portrait download→Reels,
      camera video not in Reels; overrides remembered.
- [ ] Reels swipe up/down, loop, tap pause, long-press options;
      off-screen clips not decoding (check CPU/battery).
- [ ] Movie player: vertical swipe changes volume/brightness, never
      changes video.

UI / Liquid Glass:
- [ ] Every `ELEMENTS.md` element checked Glass ON and OFF: same
      layout, readable text, correct selected states.
- [ ] Settings toggle flips all elements immediately; choice persists
      across restart; glass never turns itself off on the low-end phone.
- [ ] Light and dark themes; no yellow/orange/warm colours anywhere.
- [ ] Sheets: drag dismiss, tap-outside dismiss, movie keeps playing.
- [ ] TalkBack labels, large touch targets, reduced-motion setting.
- [ ] First run: one permission ask, denial handled gracefully,
      empty states useful before any import.

Permissions and privacy:
- [ ] Each permission requested only when needed, with plain
      explanation; denial does not break unrelated features.
- [ ] No network traffic in core use (verify); subtitle search only
      on explicit user action.

## Recording results

For each test run record: date, build/version, device (model, Android,
RAM), test file, expected vs actual, pass/fail, notes. Update
`FEATURES.md` status to **verified** only with such a record behind
it. Keep raw logs/screenshots with the run notes, not in marketing
copy.
