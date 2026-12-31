# SlideMD

A native Android (Kotlin, Jetpack Compose, Material 3) academic presentation
app built around a writing-first Markdown language, also called SlideMD.

**Status:** implementation bootstrap (skeleton verified). Discovery is paused;
requirements and decisions live in
[`docs/discovery/PROJECT_STATE.md`](docs/discovery/PROJECT_STATE.md). This tree
is a first skeleton: a pure-Kotlin `:core` parser and a minimal Compose
editor/preview screen. Most of the product (real Markdown rendering, layout
engine, PDF, SAF storage, themes, diagrams, math) is not implemented yet.

| Area | State |
| --- | --- |
| Implemented | Core model + deck shell parser, 12 JUnit tests, Compose editor/preview skeleton, Gradle config, CI workflow |
| Tested and verified | Core unit tests (12 JUnit tests) and debug APK build via GitHub Actions run [#53050444737](https://github.com/Hysm25/Slide.md/actions/runs/53050444737) — **success** on 2026-12-31 (commit `7f645b3`) |
| Implemented, not yet verified | Runtime/UI behavior of the Compose app on a device or emulator (CI only builds the APK and runs JVM tests); release builds/signing; parser edge cases outside the 12 tests |
| Planned | Real Markdown renderer, layout engine, SAF storage/autosave, themes/fonts, math, diagrams, charts, code highlighting, numbering/refs, RTL, presenting, PDF export, settings, spikes V1–V3 |
| Unresolved | V7e, V8, V9, V10, T20–T24 (carried forward from discovery) |

## Layout

| Path | Purpose |
| --- | --- |
| `core/` | Pure Kotlin/JVM module: SlideMD model, parser, later the layout engine and display list. Must not depend on Android. |
| `app/` | Android app module: Compose UI, SAF storage, Compose/PDF render backends. |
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

First CI run: **success** ([run #53050444737](https://github.com/Hysm25/Slide.md/actions/runs/53050444737),
2026-12-31, commit `7f645b3`) — `:core:test` and `:app:assembleDebug` both
succeeded and the debug APK uploaded. The app's runtime UI has not been run on a
device or emulator yet.
