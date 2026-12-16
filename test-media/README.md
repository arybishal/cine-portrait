# Test Media

Where legal test clips for Cine Portrait come from, and what the set
must cover. **Never commit copyrighted movies or downloaded
commercial content to this project.** Test files themselves are not
committed (`.gitignore` excludes media in this folder); this README
records how to obtain or create them so any builder can rebuild the
set.

## Sources (legal only)

- Creative Commons / public-domain sample films and clips (check the
  licence of each file and record it in the table below).
- Official codec/format sample files published for testing by codec
  and container projects.
- Self-recorded clips: two-person dialogue, group scene, wide shot,
  dark scene, portrait phone video — recorded for this project.
- Generated synthetic clips (test patterns, colour bars, moving
  shapes) created with local tools for seek/crop precision checks.
- Transcoded variants of the above legal clips to cover codec
  combinations (e.g. the same clip as H.264/AAC MP4, HEVC/AC3 MKV,
  HEVC 10-bit, AV1, dual-audio, embedded subtitles). Transcoding a
  legal clip for testing is the preferred way to fill matrix gaps.

## Required coverage

See `../TESTING.md` for the full matrix. Minimum set:

| Category | Needed |
|---|---|
| Containers | MKV, MP4, AVI, MOV, WebM |
| Video codecs | H.264, HEVC 8-bit, HEVC 10-bit/HDR, AV1 |
| Audio codecs | AAC, MP3, AC3, E-AC3, DTS; one dual-audio file |
| Subtitles | Embedded track, external .srt/.ass, out-of-sync file |
| Resolutions | 720p, 1080p, 4K, one high-bitrate file |
| Shapes | 16:9 landscape, 9:16 portrait, taller portrait, square |
| Dialogue | Two-person conversation (speaker switching), group scene |
| Hard scenes | No face, wide shot, fast cuts, dark scene |
| Portrait clips | Short downloaded-style portrait clips (self-made or CC) for the Reels feed |

## Inventory (fill in as clips are obtained)

| File | Source | Licence | Container/codecs | Purpose |
|---|---|---|---|---|
| `phase5-demo/dialogue_1280.mp4`, `dialogue_tiny.mp4` | Generated synthetically with local ffmpeg from still face photos (`f1`, `f2`, placeholders) + animated mouth ellipses + gated tone audio | Project-owned synthetic test clip | MP4, H.264 baseline, AAC; 1280x720 and 320x180, 20 s | Two-person dialogue, single continuous shot: speaker A 0.3–1.9, 2.35–3.8, 8.3–11.8, 16.3–19.8 s; speaker B 4.3–7.8, 12.3–15.8 s; 220 ms B blip 2.0–2.2 s; both faces on screen |
| `phase4-demo/facefollow_tiny.mp4` | Generated synthetically with local ffmpeg from still face photos + landscape photo + silent audio | Project-owned synthetic test clip | MP4, H.264 baseline, AAC; 320x180, 24 s | Four 6 s scenes: face left, face right, landscape (no face), two faces |

For each clip record: source, licence, container, video/audio codecs,
resolution, duration, and which test it serves. A clip without a
recorded legal source does not enter the set.
