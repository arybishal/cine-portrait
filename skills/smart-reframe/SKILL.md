---
name: smart-reframe
description: Implement Cine Portrait Smart Reframe — portrait crop following the speaking character (face detection, speaker scoring, crop smoothing, scene cuts, crop-map cache) within a low-end phone performance budget. Use for any reframe, detection, or crop work.
---

# Smart Reframe (Auto Director)

Read `../../DESIGN.md` §1, §5.1, §6 and `../../ARCHITECTURE.md`
first. This is the headline feature: landscape movies play
full-screen in portrait and the crop follows the speaking character.

## Pipeline

1. **Decode** with Media3/ExoPlayer to a GPU surface; apply the
   portrait crop as a shader/transform. Cropping itself is nearly
   free — never re-encode or copy frames on CPU for display.
2. **Detect faces** with a light model (ML Kit / MediaPipe BlazeFace
   class; final choice is an open decision judged on low-end
   performance and app size) on downscaled frames (~320px wide) at
   **3–5 fps**, not every frame.
3. **Score the speaker:** per-face mouth movement matched against
   voice activity from the audio track. Highest score wins, with
   **hysteresis** (a challenger must win clearly and persist briefly)
   so fast dialogue does not flicker between faces.
4. **Move like a camera operator:** crop centre eases toward the
   target with capped speed and smoothing; never jump mid-shot.
   Scene-cut detection resets framing instantly at cuts, where a jump
   is invisible.
5. **Fallbacks:** no face → largest/moving subject → centre crop.
   Wide shots ease to a looser crop instead of cutting people off.
   Follow-strength setting controls crop tightness.
6. **Cache the crop map:** timestamp → crop centre/zoom per movie,
   stored locally. Replay uses the map with zero detection.
   Look-ahead/pre-scan is optional; battery-saver mode lowers
   detection rate. Detect stale maps (file changed) and rebuild.

## Modes

Speaker (default), Face, Centre, Manual (pinch/drag), Off (full
landscape fit). One-tap landscape escape always available; returning
to portrait restores the previous mode and framing.

## Performance budget (hard rules)

- Detection is the only real cost: sampled, downscaled, pausable,
  and skipped entirely when a crop map exists.
- Must run acceptably on a 2–3 GB RAM phone while hardware decoding;
  measure CPU/battery/heat on that device — never claim smoothness
  from an emulator or flagship.
- If detection cannot keep up, degrade gracefully: lower detection
  rate, then Face mode, then Centre — without stuttering playback.
  Playback smoothness always wins over reframe cleverness.
- Crop-map storage: size visible in Settings, one-tap cleanup.

## Quality rules

- Speaker stays framed with headroom; do not crop through faces.
- Switching speakers glides; only scene cuts may snap.
- Honest limit: 16:9 → 9:16 keeps ~1/3 of the width; 1080p looks
  softer in portrait. Do not hide this; landscape escape stays one tap.
- Analysis is on-device only; no frames or audio leave the phone.

## Verification

Use the dialogue test clips in `../../TESTING.md`: single speaker,
two-person dialogue, group scene, no-face, wide shot, fast cuts, dark
scene. Record device, file, expected vs actual. Update
`../../FEATURES.md` status only with that evidence.
