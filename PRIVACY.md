# Cine Portrait — Privacy

Plain-language privacy model. This document is the source for the
in-app privacy text and the published privacy policy required for
Play Store submission. It describes the planned behaviour; update it
in the same change as any behaviour change, before release.

## The short version

Cine Portrait is a local video player. It plays video files already on
your device. It ships with no movies or content, and it does not
download copyrighted content. There is no account and no sign-up.
Your movies, library organisation, viewing positions and Smart Reframe
analysis stay on your phone.

## What stays on the device

- **Your video files** are never uploaded. Importing a video records
  where the file already is; it does not copy or send it anywhere.
- **Smart Reframe analysis** (face/speaker detection, crop maps) runs
  entirely on the phone. Crop maps are stored locally, their size is
  shown in Settings, and they can be deleted there.
- **Library data** — folders, classification, favourites, resume
  positions, per-movie audio/subtitle/speed/reframe choices — is
  stored locally only.
- **Playback recovery logs** (codec, device model, recovery step that
  worked) are kept locally for diagnosis and are not sent anywhere
  unless a future, explicit, opt-in reporting feature is added and
  this document is updated first.

## Network use

The core app works fully offline. The only network feature is
**optional online subtitle search** (Subtitles sheet → Search online),
and it runs only when the user taps Search or taps a subtitle result.
It uses the MySubs.org public API (`https://mysubs.org/api/v1`).

- **What is sent:** only the search text the user submits (prefilled
  with the video's file name, editable). The video file, its location,
  the library and viewing history are never sent. No account, key,
  device ID or advertising ID is sent.
- **What is received:** matching title names and subtitle file lists,
  and — only when the user taps a result — the subtitle file itself.
  The downloaded file is saved in the app's private storage.
- **Who else is involved:** MySubs.org is a third-party site that sees
  the request (including the device's IP address, as with any web
  request). Its subtitle files are community uploads; copyright belongs
  to their uploaders, and files can be removed through the site's DMCA
  process.

No other network calls, analytics, advertising or tracking exist in
the app. Any future network feature must be added to this document and
the store data-safety declaration before release.

## Permissions (minimal, explained)

Each permission is requested only when the related feature is used,
with a plain explanation in the app:

| Permission | Why |
|---|---|
| Video/media access | To find and play videos on the device and show folders that contain videos |
| Internet | Only for optional online subtitle search (MySubs.org) when the user taps Search; nothing is sent otherwise |
| Notifications (if used) | Playback controls for background audio / mini-player (not requested in the current build) |
| Storage access for SD/USB (if used) | To browse and play videos on external storage the user selects |

No contacts, location, microphone, camera, or account permissions are
needed for the planned features. Denying a permission disables only
the related feature.

## Sharing

Sharing uses the system share sheet at the user's explicit action;
the app itself sends nothing to third parties. Subtitle search
(MySubs.org) is the single third-party interaction described above.

## Children and content

The app contains no built-in content and no social features (no
likes, comments, following, or feeds from other users). It plays
files the user already has. Screen lock can disable touch controls.

## Changes

If data handling ever changes, this document, the in-app text, the
published privacy policy and the Play Store data-safety form are
updated together, before the changed version is released.
