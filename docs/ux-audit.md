# UI and UX audit and polish

Audit of every screen of the web build (480×880 and 360×740 viewports), then the fixes made.
Game rules and levels are unchanged (`engine/` is untouched).

## Audit: friction found

### Feedback
- The tapped lantern gave no response of its own (`indication = null`). The first visible change came
  150 ms later, when the neighbours started to fade, and the first sound came at 160 ms.
- No haptics anywhere.
- Undo had sound, Restart had none. Buttons that change screens had no sound.
- The win was a 900 ms card fade after a 300 ms delay. There was no moment on the board itself.
- "Lend only what you have" mode silently ignored taps on dark lanterns. The only response was a
  screen-reader announcement.
- Tapping a locked street did nothing. Disabled buttons give no reason.

### Motion
- Durations and curves were ad hoc: 170 ms linear, 220 ms + 150 ms delay, 900 ms + 300 ms delay.
- Screens swapped with no transition.
- The board jumped when the hint card appeared and again when the solved card replaced the controls
  (about 100 px on street 4).
- The status line changed between one and two lines as the announcement text grew, moving the board.
- Reduced motion was an in-game switch only. The device setting was ignored.

### Visual system
- The solved card and dialogs used Material's default grey surfaces (`#3A3A40`-ish), off-palette.
- No type scale, spacing grid or radius tokens. Spacing ranged over 2, 4, 6, 8, 10, 12, 16, 20, 24, 28 dp.
- Dark only. No light theme, no following the device.

### Onboarding
- Street 1 taught by caption only ("Tap the dark lantern beside the light…").
- "How to play" was a five-sentence text wall in a dialog.
- No help offered when a player was stuck. The hint ladder waited to be found.

### Navigation
- Android Back closed the app from every screen (no handler).
- Back from a street always went to Streets, even when you came from Home.
- A half-done street was lost on restart. Continue went to the next unsolved street, not the one
  you were playing.
- The last street's solved button pushed the street list with no way back to Home except two Backs.

### Accessibility
- Locked street tiles: text at about 3.1:1 (fails AA 4.5:1) and nearly invisible borders.
- Dark lantern rings: 3.2:1 on cobbles, a borderline pass for graphics.
- The two cobble shades in "Shades" view differ by only 1.5:1, and only by colour.
- Settings: only the small switch toggled. The row looked tappable but was not, and the switch
  announced twice.
- No in-game text size. Web and desktop have no OS font scale.
- Workshop "−" and "+" buttons read as "minus" and "plus" with no object.
- On a 360 dp phone a 7-column street gave 47 dp tiles (under 48 dp), and "Shades" wrapped to two lines.
- TopBar titles cut off with no ellipsis.

### Performance
- The hint solver (`Hints.view`) ran on every recomposition, including every mouse-hover change.
- Android rendered 44.1 kHz audio on every tap, which adds latency before the first sound.
- Android showed the system theme's window colour before Compose drew.
- The web page was a blank dark screen while the 10+ MB wasm loaded.

## Fixes

### Feedback juice
- Every board tap now answers on the next frame: the tapped lantern dips (scale 0.9 to 1 in 150 ms),
  a ripple ring spreads from it, a soft wooden knock plays at 0 ms, and a light haptic tick fires.
  The neighbours still change as the travelling light arrives.
- Haptics through Compose's `LocalHapticFeedback`: tick on tap, segment tick on undo, gesture end on
  restart, reject on refused taps, confirm on win, toggle on/off on switches. There is a Vibration switch.
- Sounds for restart, refused taps and UI clicks (`SoundDesign.press/reject/reset/click`).
- Win celebration: a wave of warm light rolls out from the last tap across the board (800 ms),
  with the confirm haptic and the existing chord. The result card then slides up.
- Refused taps shake the lantern and outline it red, with a reject haptic and sound.
- Locked streets explain themselves: "Street 7 opens after 2 more solved streets."
- All feedback lives in one class (`ui/Feedback.kt`) so every screen responds the same way.

### Motion
- `Motion` tokens: 150 / 220 / 300 ms, enter, exit and standard curves; 800 ms for the win only.
- Screens slide and fade by direction (220 ms in, 150 ms out).
- No layout jumps: the solved card overlays the controls, which keep their space. The status line
  is one fixed line; the fuller announcement goes to screen readers only. Hint cards expand smoothly.
- Reduced motion follows the device too (Android "Remove animations", iOS Reduce Motion, web
  `prefers-reduced-motion`). With it, every transition is instant; sound and haptics stay.

### Visual system
- One palette per mode in `StreetColors`, every Material surface mapped to it (no stray greys).
- Night (dark) and Day (light) themes, each with a high-contrast variant. Theme follows the device
  by default, or pick Night/Day in Settings.
- Type scale (`Typography`), spacing grid (`Space`: 4, 8, 12, 16, 24, 32; 48 dp touch), radii (`Radius`).

### Onboarding
- Street 1 teaches by doing: the lantern to tap breathes with a soft ring. If the player taps
  the wrong one, the ring moves to the next useful tap. No extra text.
- "How to play" is three short lines.
- Contextual help: after two failed attempts (two restarts, or wandering past twice the shortest
  answer plus two) a "Stuck?" card offers the first hint and the Hint button fills in.

### Navigation
- A real back stack. Back returns where you came from, and the back button names it.
- Android Back walks the stack and leaves the app only from Home. Escape does the same on desktop and web.
- Restart (renamed from Reset) and Undo stay in the same place on every street.
- Half-done streets are saved tap by tap and restored, Undo history included. Continue on Home
  returns to the street you left. Launch to play is one tap.

### Accessibility
- Lit and dark stay shape-coded (filled disc with rays vs hollow ring). The dark shade in "Shades"
  view is now hatched, so the split never relies on colour. Ring contrast raised to 4.3:1.
- Text size setting (Default, 115 %, 130 %) on top of the device scale. Level tiles and bars grow
  with text instead of clipping.
- Settings rows toggle as a whole (`toggleable`, role Switch). Theme and text size are radio groups.
- Labels: "Back to Streets", "Fewer rows" / "More rows", tiles announce "try tapping here" when guided.
- Every tappable thing is at least 48 dp. The board padding was reduced so a 7-column street fits
  48 dp tiles on a 360 dp phone. Controls wrap instead of squeezing.
- Locked streets use readable text (8.7:1) with a faint border.

### Performance
- The hint and guide solvers are memoised on the lights and hint tier, so hover no longer reruns them.
- The guide pulse is read in the draw phase only, so it redraws without recomposing the board.
- Android audio renders at 22.05 kHz, half the work before the first sound.
- Android window background matches the theme, so launch never flashes.
- The web page shows a breathing lantern until the game draws.

Not measured here: frame times on a low-end Android device and cold start on a phone. Both need
a real device. Next step there is a baseline profile and R8 for release builds.

## Screenshots

CI publishes "before" shots to the `ci-screenshots` branch (from `main`) and "after" shots for
this pull request to `ci-screenshots-pr-<number>`. New shots cover the Day theme, a 360 dp phone,
the street 1 guide, a tap mid-feedback, the win wave, the stuck nudge and a locked-street tap.
