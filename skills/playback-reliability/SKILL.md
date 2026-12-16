---
name: playback-reliability
description: Cine Portrait playback engine reliability — Media3/ExoPlayer + FFmpeg audio fallback, pre-flight codec checks, MKV/codec handling, and the pause-to-sound-only watchdog. Use for any player, codec, decoder, or surface-lifecycle work.
---

# Playback Reliability

Read `../../DESIGN.md` §10 first. Two user-visible failures drive this
skill: MKV files that "don't play" on small phones, and pause→resume
giving sound only with no picture.

## Engine

- **Media3 / ExoPlayer** primary, hardware video decoding first.
- **FFmpeg decoder extension** for audio codecs phones lack
  (DTS/AC3 class). Only needed decoders compiled in; ABI splits keep
  download small; check LGPL obligations before release.
- Software **video** decode only as a guarded fallback: capped output
  resolution, frame dropping allowed, reframe analysis reduced/paused,
  battery/heat warning shown. libmpv is plan B if Media3+FFmpeg
  proves insufficient; libVLC is not first choice.

## Container vs codec

MKV is only a box. What matters is inside: H.264 (almost everywhere),
HEVC 8-bit (most phones), HEVC 10-bit/HDR (many low-end phones
cannot), AV1 (newer phones), old MPEG-4/DivX (rarely supported);
audio AAC/MP3 fine, AC3/E-AC3 some phones, DTS often unsupported.
Plus bitrate, resolution vs decoder limits, unusual frame rates.
Never promise "MKV support" — know what is inside each file and what
this phone can decode, before play.

## Pre-flight check (before play)

1. **Probe on library entry:** container, video codec/profile/bit
   depth, resolution, fps, bitrate, audio codecs, subtitle tracks.
   Cache metadata.
2. **Ask the phone:** `MediaCodecList` for supported codecs, max
   resolution/fps, profiles.
3. **Badge in the library**, plain language, before the user taps:
   "Plays smoothly" / "May use more battery" / "Sound only on this
   phone".
4. **Decision tree on play:**
   - HW video + supported audio → normal path, reframe on.
   - HW video + unsupported audio → FFmpeg software audio only.
   - Unsupported video → guarded software decode (above) or honest
     refusal naming the exact codec — never a generic "cannot play".
   - Truly impossible → honest message with the reason.

## Pause → sound-only watchdog

Causes: surface destroyed while paused/backgrounded and not
recreated; decoder released under memory pressure; seek landing
between keyframes; A/V timestamp desync.

Rules:
- Correct surface lifecycle across pause, mini-player, PiP, rotation.
  Never release the decoder on a simple pause.
- On resume, verify the first video frame actually renders.
- **Watchdog:** audio position advancing but no new video frame for
  ~1.5s → recover in steps without losing position:
  1. flush decoder, seek to nearest keyframe;
  2. recreate surface and reattach;
  3. switch to fallback decoder for that file, remember the choice.
- User sees at most a brief buffering shimmer — never black screen
  with sound and no explanation.
- Log recoveries locally (codec, device model, step that worked).
  Logs stay on-device (see `../../PRIVACY.md`).

## Tracks and comfort

Dual-audio selection with language labels, audio delay, embedded and
external subtitles, online subtitle search (legal/open source only),
subtitle styling and delay sync, chapters, speed 0.25×–3×,
long-press 2×, resume, seek thumbnails, PiP, background audio,
mini-player, screen lock. Per-movie memory for track/speed/reframe
choices.

## Verification

Full matrix in `../../TESTING.md`. Release rule: **no build ships if
pause→resume or MKV samples fail on the low-end test phone.**
Record device, file, expected vs actual for every claim.
