---
inclusion: fileMatch
fileMatchPattern: ['app/src/main/java/com/paxti/hdrezkaapp/models/**']
---

# Scraping & models guidance

This steering applies when touching `models/` (the scrape-and-parse layer).

## Ground rules

- Models are **stateless `object` singletons**. They build requests via
  `BaseModel.getJsoup(...)` and turn HTML/JSON into `objects/` data classes. No view logic,
  no Android UI references.
- **There is no API** — parsing relies on the site's CSS selectors and markup. When something
  "doesn't load," first suspect that the **site HTML/endpoint changed** or the **mirror
  (`SettingsData.provider`) is down/blocked**, before assuming a logic bug.
- Endpoint paths are concatenated onto `SettingsData.provider` (e.g. `/ajax/get_cdn_series`,
  `/engine/ajax/quick_content.php`). Never hardcode a full domain — always go through `provider`.

## Conventions to match

- Keep CSS selectors as named `const val`s at the top of the model (see `FilmModel`), so a
  site change is a one-line fix.
- All HTTP must go through `BaseModel.getJsoup` (it sets the user agent, the
  `X-App-Hdrezka-App` header, the 30s timeout, and `ignoreContentType`). Don't create raw
  `Jsoup.connect` calls.
- Scraping/parse failures should surface as exceptions that a presenter can route through
  `utils/ExceptionHelper.catchException(...)` — don't swallow them silently.
- Auth is cookie-based (`utils/CookieStorage`, `webkit.CookieManager`); reuse it rather than
  re-implementing session handling.

## When fixing scraping bugs

1. Confirm the mirror responds (try the `provider` URL).
2. Fetch the relevant page/endpoint and diff the markup against the selectors in the model.
3. Update the `const val` selectors; keep the data-class shape stable for callers.
