# Minimal permissions — Cine Portrait

Declared in AndroidManifest.xml. Each is requested only when the related
feature is used, with a plain explanation in the app.

| Permission | Where used | Plain explanation shown to the user |
|---|---|---|
| READ_MEDIA_VIDEO (API 33+) | Library scan / Movies / Folders | To find and play videos on the device and show folders that contain videos. |
| READ_EXTERNAL_STORAGE (API 26-32, maxSdkVersion 32) | Same as above on older Android | Same as above. |
| INTERNET | Optional online subtitle search only, on explicit user action | Used only when you search for subtitles online. Sends only the search text you type. No ads, no analytics, no tracking. |

Not requested (and not needed):
- No POST_NOTIFICATIONS (no foreground service, no notification).
- No MANAGE_EXTERNAL_STORAGE (external storage is browsed via the system
  file picker / SAF, user-selected only).
- No contacts, location, microphone, camera, account, phone-state or
  Bluetooth permissions.

Denying a permission disables only the related feature (for example, denying
media access leaves the app usable but with an empty library and an import
option via the system picker).

Data-safety form answers (summary):
- Data collected: none by default. Subtitle search sends only the search
  text the user types, to the subtitle source, only on explicit action.
- Data shared: none by the app itself.
- Data stored on device: library metadata, resume positions, per-movie
  choices, crop maps, recovery logs. All local, deletable in Settings.
- Encryption in transit: HTTPS for subtitle search.
- Deletion: uninstall removes app data; Settings provides Clear for crop
  maps and recovery logs.
