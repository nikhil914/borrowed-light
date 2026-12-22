# Borrowed Light

*The switch never controls itself.*

A puzzle game in Compose Multiplatform for Android, iOS, desktop and web.
Tapping a lantern flips its four orthogonal neighbours between lit and dark. The
tapped lantern itself never changes. Turn every light off.

## Modules

| Module | What it holds |
|---|---|
| `engine` | Pure Kotlin: board model, GF(2) solver, curation metrics (forced relight, greedy failure, tempting moves, deduction share), generator, the 70 levels. No Compose. |
| `shared` | Compose UI and game state for all platforms, plus platform sound output. |
| `androidApp`, `desktopApp`, `webApp`, `iosApp` | Thin launchers. |

## Run

```
./gradlew :desktopApp:run                   # desktop
./gradlew :webApp:wasmJsBrowserDevelopmentRun   # web, opens a browser
./gradlew :androidApp:installDebug          # Android device or emulator
```

For iOS, open `iosApp/iosApp.xcodeproj` in Xcode and run. The Xcode build calls Gradle.

Without an Android SDK or Google Maven, add `-Pborrowedlight.android=false`. The
Android-only lines in the build scripts are marked `//region android`, and the
settings script builds from a copy without them.

## Release

See [docs/play-store-release.md](docs/play-store-release.md) for signing, the release workflow and the Play Console answers.
Privacy policy: https://nikhil914.github.io/borrowed-light/privacy/

## Tests

`./gradlew :engine:jvmTest` checks the solver (for example, the kernel formula
gcd(m+1, n+1) - 1 on rectangles) and locks in each level's design property:
unique shortest answers, forced setbacks in L4-5, L12-20 and most of L22-70, the one-shade split in L6 and L26,
pure deduction in L8-10 and L21-22, every bridge and self-lighting lantern being needed (L14, L18, L20, L31-50 and four late streets),
two answers of different lengths in L16 and in every Canal street (L51-60).

## Design notes

- Levels are generated from all-off by tapping, then filtered with the solver.
  Main-path rectangles have unique answers (2x3, 2x4, 3x4, 4x5, 4x6, 5x6, 6x7); squares never do.
- The checkerboard split is visible ("Shades") and is hint tier 1. Hints climb:
  split, one lantern in every answer, half the answer, full answer (spoiler, live).
- Tapped lanterns carry a chalk mark. Tapping again takes the tap back.
- The bridge lantern reaches all eight neighbours and joins the two halves. The
  self-lighting lantern in the finale is the one switch that controls itself.
- The first hint is free; the other two are counted.
- After a solve the game shows the shortest answer. There is no par gate.
- Tonight's street: one seeded puzzle per local date with a spoiler-free share card.
- Workshop: paint a street and see live solvability, answer count and difficulty signals.
- Accessibility: lit/dark use shape as well as colour, screen-reader labels and a live
  status line, full keyboard play (arrows, Space, U, R, H), reduced motion and high contrast.
- Lend only what you have: a post-game rule where only lit lanterns can be tapped. A tapped
  lantern stays lit, so the goal is to leave one burning (two on Narrowboat).
- Dimmest route: from street 17 and on nightly streets, a second goal for the order of the taps.
  Finish in the shortest answer with the fewest lanterns lit at the brightest moment.
- Finishing a chapter unlocks a lantern colour. Marks and colours never gate progress.
