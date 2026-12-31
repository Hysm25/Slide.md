# SlideMD

A native Android (Kotlin, Jetpack Compose, Material 3) academic presentation
app built around a writing-first Markdown language, also called SlideMD.

**Status:** implementation bootstrap. Discovery is paused; requirements and
decisions live in
[`docs/discovery/PROJECT_STATE.md`](docs/discovery/PROJECT_STATE.md). This tree
is an early skeleton: a pure-Kotlin `:core` parser and a Material 3 adaptive
editor/preview shell. Most of the product (real Markdown rendering, layout
engine, PDF, SAF storage, themes for slides, diagrams, math) is not implemented
yet.

| Area | State |
| --- | --- |
| Implemented | Core model + deck shell parser, 12 JUnit tests; Material 3 adaptive workspace (phone bottom `NavigationBar` with Edit/Preview, tablet `NavigationRail` with Edit/Split/Preview, ratio-fit slide preview, live preview, light/dark theme); Gradle config; CI workflow |
| Tested and verified | Core unit tests (12 JUnit tests) and debug APK build via GitHub Actions run [#53053154518](https://github.com/Hysm25/Slide.md/actions/runs/53053154518) — **success** on 2026-12-31 (commit `2d8b911`, UI redesign plus disabled-button contrast follow-up); earlier runs also passed |
| Implemented, not yet verified | Runtime/visual behavior of the Compose UI on a device or emulator (edge-to-edge insets, keyboard behavior, phone/tablet layouts, light/dark themes, aspect-ratio rendering); release builds/signing; parser edge cases outside the 12 tests |
| Planned | Real Markdown renderer, layout engine, SAF storage/autosave, slide themes/fonts, math, diagrams, charts, code highlighting, numbering/refs, RTL, presenting, PDF export, settings, spikes V1–V3 |
| Unresolved | V7e, V8, V9, V10, T20–T24 (carried forward from discovery) |

## Layout

| Path | Purpose |
| --- | --- |
| `core/` | Pure Kotlin/JVM module: SlideMD model, parser, later the layout engine and display list. Must not depend on Android. |
| `app/` | Android app module: Material 3 theme (`theme/`) and Compose workspace (`ui/`), later SAF storage and Compose/PDF render backends. |
| `.github/workflows/android.yml` | The only build path: core tests + debug APK on GitHub Actions. No local Gradle/Android builds are required or expected. |

## Build

The repository is connected to `git@github.com:Hysm25/Slide.md.git`. Pushing
to `main` or running the **Android CI** workflow manually (GitHub Actions) runs
`gradle :core:test` and `gradle :app:assembleDebug` (Gradle 8.10.2 installed by
`gradle/actions/setup-gradle@v6`; no wrapper jar is committed) and uploads the
debug APK as artifact `slidemd-debug-apk`. Do not build locally on the phone or
in Termux.

Pinned toolchain (provisional, see the discovery document): Gradle 8.10.2,
Android Gradle Plugin 8.7.3, Kotlin 2.1.0, Compose BOM 2024.12.01,
compileSdk/targetSdk 35, minSdk 26, JDK 17.

Workflow actions: `actions/checkout@v7`, `actions/setup-java@v6` (Temurin 17),
`android-actions/setup-android@v4` (installs `platforms;android-35` and
`build-tools;35.0.0`), `gradle/actions/setup-gradle@v6`, and
`actions/upload-artifact@v7`.

Latest verified code run: **success** ([run #53053154518](https://github.com/Hysm25/Slide.md/actions/runs/53053154518),
2026-12-31, commit `2d8b911`) — `:core:test` and `:app:assembleDebug` both
succeeded and the debug APK uploaded. The app's runtime UI has not been launched
on a device or emulator yet, and no runtime screenshots have been captured.
