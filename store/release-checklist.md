# Cine Portrait — Release checklist (Phase 7 prep)

Prepared 2026-12-16. Nothing uploaded. Build: 1.0.0 (versionCode 7),
signed release AAB + APK.

## 1. Identity
- [x] App name: Cine Portrait (सिने पोर्ट्रेट).
- [x] Store title set to "Cine Portrait: Portrait Movie Player" (store/listing/listing.md).
- [x] Package name app.cineportrait.player (confirmed in Play Console at first upload — still to do).
- [ ] Name availability re-checked in Play Console at first upload (not done; no upload).

## 2. Signed release build
- [x] Release signing key generated outside the repo (~/.keystores/cine-portrait/, JKS + PKCS12). Back it up securely.
- [x] Signing configured in app/build.gradle.kts via gitignored keystore.properties.
- [x] ./gradlew bundleRelease → app/build/outputs/bundle/release/app-release.aab (30.0 MB), signed (v2).
- [x] ./gradlew assembleRelease → app/build/outputs/apk/release/app-release.apk (59.3 MB), signature verified with apksigner.
- [x] ProGuard/R8 minify + shrink resources enabled; release build succeeded.
- [ ] Test the exact release bundle on the low-end phone (internal testing track) — not done; no low-end phone available.

## 3. Play Store listing assets
- [x] Short + full description prepared (store/listing/listing.md), leads with Smart Reframe.
- [x] Screenshots from the real app (not mockups) saved in store/screenshots/:
  - 01_home_continue_watching.png
  - 02_movies_with_badges.png
  - 03_portrait_playback_reframe.png
  - 04_folders.png
  - 05_home_glass_off.png
- [ ] Icon finalised (current icon is a simple placeholder — open decision).
- [ ] Cool palette check on all assets (code palette is cool; assets not separately audited).

## 4. Privacy policy
- [x] PRIVACY.md is the source; store/privacy-policy.html generated from it.
- [ ] Published at a stable URL (not done — no hosting). Host the file, then paste URL into listing.md and Play Console.

## 5. Minimal permissions with plain explanations
- [x] Manifest has only READ_EXTERNAL_STORAGE (maxSdk 32), READ_MEDIA_VIDEO, INTERNET.
- [x] No notification, storage-management, contacts, location, mic, camera or account permissions.
- [x] Plain explanations documented in store/listing/permissions.md and in-app About text.
- [x] INTERNET used only for optional subtitle search on explicit action.

## 6. TESTING.md release rule (low-end phone)
- [ ] No build ships if pause→resume or MKV samples fail on the low-end test phone.
- [ ] Status: NOT VERIFIED. Only an Android 9 (API 28) emulator with 8 GB RAM (OPPO PJJ110 image) is available; it is not a 2–3 GB low-end phone.
- [x] Pause→resume watchdog behaviour observed on the emulator (recovery log entries present), but this does not satisfy the release rule.
- [x] MKV samples (matrix_01..05) pushed and played on the emulator earlier in Phase 6; not re-run on a low-end phone.
- [ ] Full TESTING.md matrix on low-end, mid-range and flagship phones — not done.

## 7. Pre-release gates (skills/release/SKILL.md)
1. TESTING.md matrix on low-end/mid/flagship — not done (see 6).
2. Glass ON and OFF checked for every element — glass ON/OFF screenshot captured; full element matrix not run.
3. Palette check: no yellow/orange/warm colours — code palette clean (#0F766E teal, cool greys, #F5F7F9). Assets not separately audited.
4. Listing claims match verified behaviour only — listing copy describes features built in Phases 1–6; items not built (seek thumbnails, chapters, bookmarks, screenshot, screen lock, mini-player) are not claimed. OK.
5. Licences: Backdrop Apache-2.0, Media3 (Apache-2.0), nextlib FFmpeg extension (LGPL obligations to be checked before release), platform face detector (no dep). Fonts/icons: system defaults. LGPL obligations not yet checked.
6. CHANGELOG.md entry written; version code/name bumped (6→7, 0.6.0-debug→1.0.0); FEATURES.md statuses need a final truth pass.

## 8. Rollout
- [ ] Staged rollout not started (no upload). Plan: internal → closed/open testing → production percentage steps.

## Summary
Prepared and verified: signed release build (AAB + APK), listing copy, screenshots from the real app, privacy policy HTML, minimal permissions with explanations.

Not done and blocking release: low-end phone test (pause→resume + MKV), publishing the privacy policy at a stable URL, final icon, licence check (LGPL), and Play Console package-name availability + data-safety form (requires upload, which was not requested).

No uploads were made.
