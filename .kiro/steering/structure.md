---
inclusion: always
---

# Project structure & conventions

Single Gradle module `:app` (root project name `OnlineFilmsTracker`).
Package / `applicationId`: `com.paxti.hdrezkaapp`. Sources under
`app/src/main/java/com/paxti/hdrezkaapp/`.

## MVP layering — keep the fan-out

A feature is split across packages; **do not collapse scraping or orchestration into fragments**:

- `views/viewsInterface/*View.kt` — the View contract (what a presenter calls back into).
- `presenters/*Presenter.kt` — orchestration. Runs work off the main thread with coroutines,
  calls Models, pushes results to the View interface on `Dispatchers.Main`. Errors funnel through
  `utils/ExceptionHelper.catchException(...)`.
- `models/*Model.kt` — **stateless `object` singletons that scrape & parse** (Jsoup → data classes).
- `objects/*.kt` — plain `Serializable` data holders (`Film`, `Actor`, `Stream`, …), passed
  between fragments via `Bundle`.

When adding a feature, extend the matching `*View` + `*Presenter` + `*Model` (+ `objects/` class).

## Package map

- `views/fragments/`, `views/adapters/` — **Mobile UI** (RecyclerView, ViewPager).
- `views/tv/` — **Android TV (Leanback) UI** (`grid/` card presenters, `NavigationMenu`,
  `player/` ExoPlayer). See `android-tv.md`.
- `views/MainActivity.kt` — the single Activity hosting all fragments for both modes.
  `views/tv/player/PlayerActivity.kt` is the only other Activity.
- `clients/` — mobile WebView player clients.
- `db/` — Room entities/DAOs; `models/AppDatabase.kt` is the `@Database`.
- `objects/SettingsData.kt`, `objects/UserData.kt` — global singletons for settings & user.
- `constants/`, `utils/`, `controllers/`, `interfaces/`, `broadcasts/`.
- Resources: default `res/layout`, `res/values` = mobile; `res/layout-television`,
  `res/values-television` = TV. Strings are Russian.

## Conventions

- **Navigation goes through `utils/FragmentOpener`**, not manual `FragmentTransaction`s — it
  branches on `SettingsData.deviceType` and manages TV nav state.
- **Always branch UI changes on `SettingsData.deviceType`** (`DeviceType.TV` / `MOBILE`) so a
  change for one form factor doesn't degrade the other.
- All settings read/write go through the `SettingsData` singleton; user state through `UserData`.
- Coroutines are mostly `GlobalScope` (not lifecycle-scoped) — never touch views directly from a
  background coroutine; route results back through the `*View` interface (presenter already
  marshals to the main thread).
- Bumping a Room entity requires a DB version bump + migration (`@Database version`, schemas
  export to `app/schemas`).
