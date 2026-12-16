# Cine Portrait — Step-by-Step Agent Prompts

How to run this project in a coding agent, best way:

1. Unzip `cine-portrait.zip`. Open the unzipped `cine-portrait` **folder**
   in the coding agent (open folder / workspace), do not drag individual
   files into a chat — the agent needs the whole folder so it can read
   every MD and skill file and create code beside them.
2. Give Prompt 0 first. Wait for its summary. Then give one phase prompt
   at a time, in order. Never give all phases at once.
3. After each phase, check the result on a real phone (especially a
   low-end one) before giving the next prompt.
4. If the agent gets stuck, paste the exact error back to it and ask it
   to fix only that, without changing design decisions in DECISIONS.md.

---

## Prompt 0 — Understand the project (always first)

```
Read AGENTS.md, README.md, DESIGN.md, ELEMENTS.md, ARCHITECTURE.md,
FEATURES.md, ROADMAP.md and DECISIONS.md in this folder, and the skill
files under skills/. Then summarise back to me, in short: what the app
is, the hard constraints, the package name, and what Phase 1 will build.
Do not write any code yet. If anything in the files conflicts, tell me
instead of guessing.
```

## Prompt 1 — Phase 1: project skeleton + player + library

```
Start ROADMAP Phase 1. Create the Android project (Kotlin, Jetpack
Compose, package app.cineportrait.player) with Home, Movies, Reels and
Folders tabs exactly as DESIGN.md and ELEMENTS.md describe, Liquid Glass
bottom navigation using the Backdrop library (Settings on/off toggle,
never auto-off), a working video player with portrait centre-crop,
double-tap seek, pinch zoom, and a library that lists only folders
containing videos. Follow skills/cine-portrait-build/SKILL.md and
skills/liquid-glass-ui/SKILL.md. Build it, run it, and tell me honestly
what you verified and what you did not.
```

## Prompt 2 — Phase 2: import + Movies/Reels classification

```
Do ROADMAP Phase 2: import landscape videos by reference (never copy
the file silently), auto-classify Movies vs Reels as
skills/library-and-reels/SKILL.md describes, long-press to move between
them, and the swipe-up Reels feed (swipe only in Reels, never in the
movie player). Verify on device and report honestly.
```

## Prompt 3 — Phase 3: playback reliability

```
Do ROADMAP Phase 3 following skills/playback-reliability/SKILL.md:
Media3/ExoPlayer with FFmpeg audio fallback, pre-flight codec check with
plain-language badges, and the pause-resume watchdog so sound-only
playback auto-recovers. Test with the TESTING.md matrix, including MKV
files, and report results per file.
```

## Prompt 4 — Phase 4: face-follow reframe

```
Do ROADMAP Phase 4 following skills/smart-reframe/SKILL.md: face-follow
portrait crop with smooth camera-like movement, scene-cut reset, and
crop-map caching. Keep the low-end performance budget. Show me a demo
clip result and honest performance numbers from the test phone.
```

## Prompt 5 — Phase 5: speaker detection (main feature)

```
Do ROADMAP Phase 5: Smart Reframe Speaker mode — crop follows the
currently speaking character using mouth movement matched with voice
activity, switches smoothly when dialogue changes, with hysteresis so it
never flickers. Follow skills/smart-reframe/SKILL.md exactly. Verify
with a two-person dialogue scene and report honestly.
```

## Prompt 6 — Phase 6: audio, subtitles, polish

```
Do ROADMAP Phase 6: dual-audio track selection, embedded + external
subtitles, legal/open subtitle search, subtitle styling and sync,
speed control, sleep timer, A-B repeat, PiP, background audio, and
per-movie memory. Keep the UI minimal with bottom sheets as ELEMENTS.md
defines. Verify each feature and update FEATURES.md status truthfully.
```

## Prompt 7 — Phase 7: release preparation

```
Do ROADMAP Phase 7 following skills/release/SKILL.md: signed release
build, Play Store listing titled "Cine Portrait: Portrait Movie
Player", screenshots from the real app, privacy policy from PRIVACY.md,
minimal permissions with plain explanations, and the TESTING.md release
rule check on a low-end phone. Do not upload anything; prepare
everything and show me the checklist.
```

## Standing rules for every prompt
- One phase at a time; verify before moving on.
- Update FEATURES.md and CHANGELOG.md after each phase, truthfully —
  never mark done what was not tested on a device.
- Design decisions in DECISIONS.md and elements in ELEMENTS.md are fixed;
  ask before changing them.
