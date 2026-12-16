---
name: release
description: Release Cine Portrait to Google Play — signing, package name, store listing, privacy policy and data-safety form, permissions declarations, screenshots, versioning and staged rollout. Use for any release, listing, or Play Console work.
---

# Release

Read `../../DECISIONS.md`, `../../PRIVACY.md` and `../../TESTING.md`
first. Nothing is built yet; this is the checklist for the first
public release and every release after.

## Identity

- App name: **Cine Portrait** (सिने पोर्ट्रेट). Store title direction:
  **"Cine Portrait: Portrait Movie Player"** — the differentiator
  matters in a crowded "Cine…" player space.
- Package name: **`app.cineportrait.player`** (branding-based reverse-domain style). A web search on 2026-12-16 found no Play
  listing for "cineportrait", but **final availability is only
  confirmed in Play Console at first upload**. The package name is
  permanent once published — confirm before first upload, and never
  change it afterwards.
- Name availability from web search is not trademark clearance;
  re-check in Play Console at listing time.

## Uploadability posture

- The app is a **local video player only**: it ships no movies or
  content and offers no downloading of copyrighted content. It plays
  files already on the user's device. Listing copy must say exactly
  that and nothing that implies a content library or downloader.
- Subtitle search uses a **legal/open source** only, with its terms
  checked and recorded in `DECISIONS.md` before the feature ships.
- **Minimal permissions**, each with a plain explanation in the app
  and in the listing (media access to find/play videos; notifications
  only if used for playback controls; external storage only for
  user-selected SD/USB browsing). No contacts, location, microphone,
  camera or account permissions.
- **Privacy policy is required** before submission: publish
  `PRIVACY.md` content at a stable URL, keep it in sync with actual
  behaviour, and complete the Play data-safety form from it
  (on-device only; subtitle search disclosed if shipped).
- No ads in the player; no account/sign-up. If monetisation is added
  later (open decision: free vs premium), update listing, privacy
  policy and data-safety form in the same release.

## Pre-release gates

1. `TESTING.md` matrix passed on low-end, mid-range and flagship
   phones. **No release if pause→resume or MKV samples fail on the
   low-end phone.**
2. Glass ON and OFF checked for every element; glass never auto-off.
3. Palette check: no yellow/orange/warm colours in app or assets.
4. Listing claims match verified behaviour only — no feature,
   performance or codec claim without a device test behind it.
5. Licences checked: Backdrop (Apache-2.0), Media3, FFmpeg extension
   (LGPL obligations), face-detection library, fonts, icons.
6. `CHANGELOG.md` entry written; version code/name bumped;
   `FEATURES.md` statuses truthful.

## Signing and build

- Release signing key generated and stored **outside** the repo
  (never committed; `.gitignore` covers keystores). Back it up
  securely — losing it blocks updates.
- Build an Android App Bundle (`./gradlew bundleRelease`, once the
  app module exists and the command is verified) with ABI splits so
  low-end downloads stay small.
- Test the exact release bundle (internal testing track) on the
  low-end phone before production rollout.

## Listing assets

- Icon: portrait phone outline, film frame/play triangle, one
  character silhouette centred in the crop; readable at small size,
  no text.
- Screenshots from real builds (not mockups) showing: portrait movie
  playback with Smart Reframe, Home/Continue watching, Movies with
  badges, Reels feed, Folders, Liquid Glass navigation, glass OFF
  state. Cool palette only.
- Short description leads with Smart Reframe portrait playback;
  full description covers Reels feed, folders/import, dual audio,
  subtitles, low-end performance, offline/no-account privacy.

## Rollout

Staged rollout (internal → closed/open testing → production
percentage steps). Watch crash/ANR reports and reviews for codec and
pause-resume failures per device; a regression on the low-end class
pauses rollout. Record each release in `CHANGELOG.md` with date,
version and verified devices.
