---
inclusion: always
---

# Product

Unofficial Android client for the **HDrezka** streaming site. It lets a Russian-speaking
audience browse, search, bookmark, and stream films and series.

## Key product facts

- **Two form factors, one app.** The same APK serves both phones/tablets and **Android TV**.
  The UI is chosen at runtime (and on first launch) — see `structure.md` and `android-tv.md`.
- **No official API.** All content comes from **scraping the HDrezka website** (HTML + AJAX
  endpoints). The site is reached through a **configurable mirror domain** because HDrezka
  domains are frequently blocked/rotated. See `scraping.md`.
- **Self-updating.** The app is distributed outside the Play Store and updates itself by
  checking a remote `version.json` / config URL and downloading an APK
  (`controllers/DownloadController`).
- **Cookie-based auth.** Login/session state is held in cookies, not tokens.

## Primary user flows

- Browse newest / category / search results → open a film → pick a voice/translation,
  season/episode, and quality → play (TV: ExoPlayer; mobile: WebView or external player).
- Bookmark films and maintain a "watch later" list (stored locally in Room).
- Read/post comments on a film.

## Audience & tone

- UI strings are **Russian** (`res/values/strings.xml`). New user-facing text should match.
- Treat scraping breakage as the most common, most user-visible class of bug.
