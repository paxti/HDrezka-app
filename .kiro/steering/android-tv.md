---
inclusion: fileMatch
fileMatchPattern: ['app/src/main/java/com/paxti/hdrezkaapp/views/tv/**', 'app/src/main/res/layout-television/**', 'app/src/main/res/values-television/**']
---

# Android TV (Leanback) guidance

This steering applies when touching the TV UI, TV layouts/values, or the Leanback player.

## Dual-UI invariants

- **Declared TV-capable but not TV-required.** `AndroidManifest.xml` sets
  `uses-feature android.software.leanback` and `android.hardware.touchscreen` both with
  `required="false"`, plus a `LEANBACK_LAUNCHER` intent-filter and `android:banner`. **Keep these** —
  they're what lets one APK serve phones and TVs. Never set leanback `required="true"`.
- TV vs mobile is selected at runtime via `SettingsData.deviceType`, chosen on first launch
  (`activity_device_chooser`), persisted to a plain `uimode` file. Switching modes restarts the
  process with `ProcessPhoenix.triggerRebirth`.

## D-pad first, no touch

- Every TV-facing view must be **focusable and reachable with the remote**, with a visible focus
  highlight. Test with arrow keys + Enter + Back — not a mouse.
- **Reuse the existing Leanback building blocks** in `views/tv/grid/`
  (`AbstractCardPresenter`, `CardPresenterSelector`, `ImageCardViewPresenter`,
  `VideoCardViewPresenter`) instead of introducing RecyclerView UI on the TV side.
- Route navigation through `utils/FragmentOpener` (it toggles `NavigationMenu.isFree` on TV).

## 10-foot / overscan UI

- TV resources live in `layout-television` and `values-television`. Keep **generous margins and
  large text** there — content near screen edges can be cut off on real TVs.

## Player

- TV player is ExoPlayer 2.15.1 + Leanback extension in `views/tv/player/`
  (`PlayerFragment`, `VideoPlayerGlue`, `PlaybackActionListener`, `seek/` storyboard scrubber).
- When changing the player, verify D-pad transport controls (play/pause/seek) and that the
  controls overlay auto-hides per `SettingsData.isControlsOverlayAutoHide`.
- Stream URLs are decoded in `FilmModel`; honor `SettingsData` flags (quality, subtitles,
  auto-play next episode).

## Golden rule

Guard form-factor-specific behavior with `SettingsData.deviceType`. A TV-only change must not
degrade mobile, and vice versa.
