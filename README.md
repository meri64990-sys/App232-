# PC Deck

[![Build APK](https://github.com/meri64990-sys/App232-/actions/workflows/build-apk.yml/badge.svg)](https://github.com/meri64990-sys/App232-/actions/workflows/build-apk.yml)

Universal console launcher, container manager and file hub for any Android phone or tablet.
Kotlin + Jetpack Compose + Material 3 · minSdk 26 · targetSdk 35.

## ⬇️ Download APK (ready build)

**[app-debug.apk — v1.3.0 (direct link)](https://github.com/meri64990-sys/App232-/releases/download/v1.3.0/app-debug.apk)** · [release page](https://github.com/meri64990-sys/App232-/releases/tag/v1.3.0)

Built by GitHub Actions (`assembleDebug`, Temurin 17, Gradle 8.7, AGP 8.5.2, Kotlin 2.0.20), ~17.5 MB.

### What's new in 1.3.0

- **Updates install over the app — no uninstalling.** A stable key (`keystore/pcdeck-release.p12`) now signs
  debug and release builds, the package id is the same for both, and CI **fails** when the APK signature
  differs from the expected SHA-256 (`53:8C:D9…:37:84`). Games, containers, saves and settings survive updates.
- **In-app updater** (Settings → Updates): reads the GitHub release feed, shows the version and APK size,
  downloads with a progress bar and opens the system installer — no browser, no manual file hunting.
- **Runtime center**: Winlator, GameHub, Termux:X11+Wine, RetroArch, PPSSPP, Dolphin, Moonlight with live
  detection, one-tap install (Play Store search) and "Open" for installed ones. Android cannot execute Windows
  binaries itself, so PC Deck detects, installs and hands the game to a real runtime instead of faking it.
- **Redesigned HUD**: compact glass overlay, colour-coded FPS (green/amber/red), 1% low, frametime sparkline
  with rounded bars, RAM in GB, battery °C with charge state, thermal warning; drag to move, tap to collapse.
- **File Hub redesign**: glass file rows with extension chips and accent category pills.

### What's new in 1.2.0

- **New UI language** (`ui/theme/Design.kt`): layered obsidian background with accent light pools,
  glass surfaces with gradient sheen, oversized black typography, section headers with accent ticks,
  poster shelf tiles with monogram covers, animated gradients and spring press feedback.
- **PC launch, not "images only":** pick `.exe`, `.zip`, `.iso`, `.msi`, `.7z`, `.rar`, a whole game folder
  or any other file (`*/*` picker). Zip archives are unpacked automatically into `app/`, the launcher scans
  up to 4 levels deep for `.exe/.bat/.msi/.iso/.sh`, saves `exePath` + `backendPackage` into `manifest.json`
  and hands the file to the installed runtime (Winlator, GameHub, RetroArch, PPSSPP, Dolphin) via Intent.
  Per-game runtime/executable selection lives in the game card — with an honest "not installed" state.
- **Library shelved layout:** hero with cover art and play button, horizontal poster shelf, add-tile,
  backend list with status dots, storage card, onboarding card for the first launch.

### What's new in 1.1.0

- **New adaptive launcher icon** (octagonal deck frame + glass play mark) for every density, 48→192 px, plus round icon.
- **One-tap adding — no dialogs:** tap *Add game file* and pick any file(s), or *Add game folder* and pick a folder.
  The container, `app/…` folders, `manifest.json` and the launch type are created automatically:
  `.html`/`.zip with index.html` → WebView game, `.pdf` → PdfRenderer, `.docx` → built-in parser,
  text/config → reader, image/video/audio → player, plain archive → archive browser,
  `.exe/.dll/.iso` → honest external backend hand-off.
- **Device auto-profile:** real RAM / cores / refresh rate / resolution detection with an Economy-Balance-MAX tier
  and recommended render scale + FPS limit; applied on a game's first launch and with the *Auto-optimize* button.
- **True full-screen launch:** edge-to-edge, cutout-aware, system bars hidden, swipe-to-reveal; toggle in Settings.
- **Smoother UI:** animated tab transitions, spring press-scale on cards, drifting hero gradient, shimmer skeletons.
Install: download on the phone → allow "Install unknown apps" → open the file. Debug build is signed with the Android debug key.

## Features

- **Unified file structure (SAF):** pick `PCDeck/` in shared storage once. Each game gets an isolated container:
  `Games/<Name>/{app,dlc,mods,configs,saves,logs,temp,manifest.json}` plus `Apps/`, `Backups/`, `Profiles/`.
- **Smart import:** new container or add to existing subfolder with auto `manifest.json` registration.
- **DLC/Mods manager:** enable/disable mods (`.disabled`), name-conflict check, SHA-256 on demand, "Show in folder".
- **Storage analyzer:** per-game breakdown, duplicate finder, 1-tap clean of `logs/`+`temp/`, export/clone/delete.
- **Honest launch (no fake x86_64):** HTML5/WebGL (`.html` or `.zip` with `index.html`), text/config, PDF, DOCX, ZIP, media.
  **Smart Backend Detection** via `<queries>`: Winlator, GameHub, RetroArch, PPSSPP, Dolphin, Moonlight, ScummVM via Intent.
- **Control Mapper:** multitouch joystick WASD (radius/deadzone/sensitivity/Auto-Sprint >85%), camera trackpad,
  gyro aim with calibration, Hold/Toggle/Turbo buttons, combos, Quick Wheel, gamepad remap, visual editor with presets
  (FPS/RPG/Strategy/Platformer/Racing), profile bind via `manifest.json`, JSON export/import to `PCDeck/Profiles/`,
  real `KeyboardEvent`/`MouseEvent` dispatch in WebView + haptics.
- **Game Boost:** per-game Economy/Balance/Max, render-resolution scale 100/85/75/60/50% (WebView `devicePixelRatio` override + canvas scaling, Bilinear/Nearest),
  FPS limit 30/45/60/90/120/Unlimited with frame pacing, optional Shizuku (`wm size/density`, 10s auto-revert, honest status),
  immersive + keep-screen-on + gesture exclusion + DND, Game Bar overlay, draggable HUD (FPS + frametime sparkline + 1% low via Choreographer,
  RAM, battery temp, thermal via `PowerManager.ThermalStatusListener`), session journal, 1-tap cache clean.
- **File Hub:** explorer, favorites, recent, batch copy/move/delete/zip, search + filters (Games/DLC/Docs/Configs/Archives/Media/System),
  config editor (`.ini/.cfg/.xml/.json/.txt/.log/.md/.csv`) with syntax-aware plain editor, find/replace, auto `.bak` in `configs/auto-backups/`, diff + 1-tap rollback,
  Time-Machine saves (manual + auto on exit, zip with timestamp, limit, 1-click restore), PDF (`PdfRenderer` + zoom), DOCX (pure Kotlin ZIP+XML),
  ZIP tree + preview + selective extract, media viewers, binary analyzer (magic bytes, MZ/PE32/PE32+, sections, strings), chunked HEX viewer, diagnostics + 1-tap report export.
- **Design:** Steam Deck / ROG Ally dark aesthetic (`#0B0D12`, `#141821`/`#1B202C`, 1dp outlines), accent themes (Cyan/Amber/Emerald/Purple),
  hero "Continue playing", carousels, grid with covers/badges, portrait bottom bar (Library/Files/Control/Game Boost) + landscape/tablet Navigation Rail + split-pane,
  shimmer/skeleton, haptics, reduced animations under Boost, RU/EN (`values/` = Russian default, `values-en/` = English) plus instant in-app switch via `ui/L10n.kt` (CompositionLocal, no restart needed).
- All file work, parsing, hashing and backups run on `Dispatchers.IO` with progress and no ANR.

## Build (GitHub Actions)

Push to GitHub → Actions runs `.github/workflows/build-apk.yml` (ubuntu-latest, Temurin 17, Gradle cache,
`./gradlew assembleDebug`) and uploads `app-debug.apk`. Push a tag `v*` to publish a GitHub Release with the APK.

## Structure

```
.github/workflows/build-apk.yml
app/src/main/AndroidManifest.xml
app/src/main/java/com/pcdeck/
  MainActivity.kt, PCDeckApp.kt
  data/ (Models, ContainerManager, StorageAnalyzer, FileHub, BackendDetector, Parsers, BackupManager, SettingsStore)
  control/ (ControlProfile, ControlOverlay, GamepadHandler)
  boost/ (GameBoost, HudMonitor)
  runner/ (GameRunner + RunnerActivity)
  ui/theme/Theme.kt
  ui/screens/ (Library, Files, Control, Boost, Settings, Tools)
app/src/main/res/values/strings.xml, values-ru/strings.xml
```

## License

MIT
