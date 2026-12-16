# Cine Portrait — Project Files Plan

Goal: any coding agent (or developer) opening this project can understand
the whole project, run it, and continue building without asking basic
questions. Files marked ✅ exist, ⬜ to create.

## Root documentation
- ✅ `DESIGN.md` — app name, design concept, screens, features, Liquid Glass,
  playback plan, home/folders/import/Reels concept.
- ✅ `ELEMENTS.md` — every UI element pre-planned in both states:
  Glass ON (Liquid Glass) and Glass OFF (simple surface), same layout.
- ✅ `README.md` — what the app is, screenshots/mockups, how to build and
  run, tech stack, folder map, links (Backdrop docs/repo).
- ✅ `AGENTS.md` — instructions for coding agents: read DESIGN.md first,
  hard constraints (low-end phones, no yellow/orange palette, Liquid Glass
  never auto-off, Settings toggle only), build/test commands, what never
  to claim without verification.
- ✅ `ARCHITECTURE.md` — modules, data flow, player engine (Media3 +
  FFmpeg audio), Smart Reframe pipeline, crop-map cache, library/import
  model, Reels feed pager.
- ✅ `FEATURES.md` — feature checklist with status (planned / building /
  done / verified on device), MVP vs later, so progress is never guessed.
- ✅ `ROADMAP.md` — build order in phases with exit criteria per phase
  (player+library → folders/import → Reels feed → face-follow →
  speaker detection → audio/subtitles → polish → Play Store).
- ✅ `DECISIONS.md` — decision log: accent colour, Liquid Glass library,
  import = reference not copy, swipe only in Reels, subtitle source,
  minimum Android version, pricing. One line per decision with date.
- ✅ `TESTING.md` — test matrix: sample files (MKV/MP4, H.264/HEVC/AV1,
  DTS/AC3/AAC, dual audio, subtitles), low-end/mid/flagship phones,
  pause-resume and MKV scenarios, release rule.
- ✅ `PRIVACY.md` — on-device analysis, no account, no upload, permissions
  explained in plain language (also feeds the Play Store listing).
- ✅ `CHANGELOG.md` — version history from first build.

## Skill files (for agents, one folder per skill)
- ✅ `skills/cine-portrait-build/SKILL.md` — how to set up, build, run on
  emulator/device, common Gradle/Android errors and fixes.
- ✅ `skills/smart-reframe/SKILL.md` — face/speaker detection approach,
  crop smoothing rules, crop-map format, performance budget on low-end.
- ✅ `skills/playback-reliability/SKILL.md` — Media3 + FFmpeg setup,
  pre-flight codec check, pause→sound-only watchdog, recovery steps.
- ✅ `skills/liquid-glass-ui/SKILL.md` — Backdrop library usage, glass
  bottom bar/sheet/slider patterns, Settings on/off, no-auto-off rule.
- ✅ `skills/library-and-reels/SKILL.md` — folder scanning (only folders
  with videos), import-by-reference, Movies/Reels auto-classification,
  swipe feed rules.
- ✅ `skills/release/SKILL.md` — signing, Play Console listing, store
  title "Cine Portrait: Portrait Movie Player", screenshots, privacy
  form, versioning.

## Project structure (when code starts)
- ✅ `app/` — Android app module (Kotlin, Jetpack Compose), Phase 1 skeleton.
- ✅ `gradle/libs.versions.toml` — single place for dependency versions
  (Compose BOM, Media3, Backdrop; face-detection library later).
- ✅ `mockups/` (v1–v4 screen mockups live under `mockups*` folders) —
  keep final approved screens here as the visual reference.
- ✅ `test-media/README.md` — where test movie files come from (never
  commit copyrighted movies; use sample/Creative Commons clips).
- ✅ `.gitignore` — build outputs, local.properties, signing keys,
  test media.

## Order to create
1. `README.md`, `AGENTS.md`, `FEATURES.md`, `ROADMAP.md` (before code).
2. `ARCHITECTURE.md` + skill files as each phase starts.
3. `TESTING.md` before first device test; `PRIVACY.md` + release skill
   before Play Store submission.
