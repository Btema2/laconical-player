# Laconical Player

Open-source Android player for local music files, inspired by Namida. Kotlin, Jetpack Compose (Material 3), Hilt, Media3, Room, Coil 3. Looks, smooth animation and privacy matter more here than feature count.

## Commands

```bash
./gradlew assembleDebug                             # APK in app/build/outputs/apk/debug/
./gradlew installDebug                              # install on a connected device
./gradlew lint
./gradlew testDebugUnitTest :core:model:test        # all unit tests
./gradlew :app:testDebugUnitTest --tests "*NavTransitionsTest"   # one test class
```

`:core:model` is a plain JVM module, so it has `test` and no `testDebugUnitTest`.

Before calling a code change done, run `assembleDebug`, `lint` and all unit tests. Animation and gesture feel can't be checked by these tests: say what still needs a look on a real phone.

## Modules

| Module | Contains | May depend on |
|---|---|---|
| `:app` | All UI, ViewModels, Coil album-art fetcher | everything |
| `:core:media` | Player, playback service, visualizer, waveform | `:core:data`, `:core:model` |
| `:core:data` | MediaStore, Room, DataStore, lyrics lookup | `:core:model` |
| `:core:model` | Plain Kotlin data classes and lyrics parsers | nothing |
| `:core:designsystem` | `LaconicalTheme`, type | nothing |

`:core:data` must not depend on Media3. If it needs Media3, define an interface there and implement it in `:core:media` (example: `EmbeddedFormatLyricsExtractor`).

Most `:app` code and all of `:core:media` is under `src/main/java`; the other modules use `src/main/kotlin`.

## Read before you edit

| If you touch | Read first |
|---|---|
| `LibraryScreen`, `FullPlayer`, `MiniPlayer`, `QueueSheet`, `LyricsSheet` | [docs/morph-transition.md](docs/morph-transition.md) |
| Gestures, drag-to-reorder, nav routes, top bar, bottom nav | [docs/compose-pitfalls.md](docs/compose-pitfalls.md) |
| Playback, queue, storage, album art, colors, settings | [docs/architecture.md](docs/architecture.md) |
| Anything named lyrics, or any network call | [docs/lyrics.md](docs/lyrics.md) |

The traps in those files were each found by shipping the bug. The mini player to full player transition is the easiest thing here to break.

## Rules

- **Look up library docs before using an API** (context7 or the official site). Dependabot keeps Compose, Media3, Coil, Kotlin and AGP very recent, so remembered APIs are often wrong.
- **Privacy:** every network feature is opt-in and off by default. No analytics or trackers. A new online feature also needs an entry in `PrivacyMeter.kt`.
- **Never lower `compileSdk` or `targetSdk` below 37.** The current Compose, Coil, Navigation and OkHttp versions need `compileSdk` 37.
- **Gradle:** AGP has Kotlin built in, so don't apply the `org.jetbrains.kotlin.android` plugin. Versions belong in `gradle/libs.versions.toml`.
- **Animation:** animate `scale`, `alpha` and `translation` in `graphicsLayer`, not size or padding. Never change state inside a `Canvas` draw block.
- **Colors:** new UI uses `LocalAppBackground`, `LocalAppSurface` and the playing track's dominant color. Many existing files have raw hex colors; leave them unless the task is about them.
- **Comments:** English, short, and only for reasons the code can't show. No placeholder code or `TODO: implement later`.
- **Scope:** don't touch files the task doesn't need.

## Git

- Commit messages follow `type(scope): summary`, for example `fix(song-info): let tall content scroll`.
- Worktrees go in `.worktrees/`.
- Plans and specs are working files. `docs/superpowers/` is git-ignored; move any decision worth keeping into `docs/`.
- If a change makes a statement in `docs/` or this file false, fix the statement in the same PR.

## Release

Do these in order. Version 1.2 shipped an APK that still said 1.1 because the bump was skipped.

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Set the same version in `VERSION`.
3. Add the version to `CHANGELOG.md`.
4. Commit as `chore(release): bump version to X.Y`.
5. Run `./gradlew assembleRelease` from that commit. Signing keys come from `local.properties`.
6. Tag that commit and publish the GitHub release.
