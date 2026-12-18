# UI brainstorm and plan (2026-12-17)

Notes only: no app code changed yet. Order of work: fix appearance bugs first, then motion, then the bigger UI direction.

## 1. Appearance: bugs to test and fix

Test harness first: a screenshot matrix (reuse `ScreenshotTest`) over every built-in style and a sample custom style, dark and light, text size small and large, phone width 360 dp and 430 dp, desktop window 1280 x 800 and 1920 x 1080, on Home, Library, Search, Now Playing and Settings. Compare pairs for contrast and clipping before touching looks.

Likely bugs found by reading the code (verify with the matrix before fixing):

- **Light mode + custom pale accent:** `styleOf` sets `onAccent = Black` for a light accent, then `DuetTheme` turns a near-white accent into `0xFF111113` in light mode, so black text sits on a near-black button. Fix: decide `onAccent` from the final accent in one place.
- **Hardcoded white/dark colours ignore the style:**
  - `HomeScreen.kt`: tile highlight `Color.White.copy(alpha = 0.07f)`, radio card white text/black badge.
  - `LibraryScreen.kt`: placeholder tile `Color.White.copy(alpha = 0.06f)` with a white border: invisible in light mode.
  - `Components.kt`: chips/tabs use fixed dark/white fills instead of `surface`/`line`.
  - `NowPlayingScreen.kt`: error colour `0xFFFFB4A8`; seek track fixed `Color.White` alphas.
  - `miniPlayerTint` and light `surface` are fixed `0xFFEDECEA` instead of derived from the style's ground.
- **Scaling:**
  - `DuetTheme` multiplies `fontScale` by `textScale` for the whole app; fixed heights and `maxLines = 1` rows can clip at Large + system font scale.
  - `coverSize` edge-to-edge plus `playerMargin`, and `cardScale` at 1.25, need checks at narrow widths.
  - Desktop `windowScale` scales density; check the player bar and sidebar at 0.6 and 1.2.
  - `StylePreview` duplicates the layout by hand, so the preview can disagree with the real screen; test them side by side.
- **Contrast:** pale accents on light grounds, dim text on song-colour grounds (`textDim` is fixed, not adapted to the tint), dots/glow effects in light mode.

## 2. Motion and interactivity: ideas

Current motion is mostly press-scale, spring page slides, crossfades and a slow backdrop drift. Ideas that feel interactive without being noisy:

1. **Cover grows into the player:** small cover in the mini player or a row expands to the big cover on Now Playing (shared bounds / shared element), instead of a full-screen slide.
2. **Player follows the finger:** the Now Playing sheet is already draggable; make the drag track the finger at 1:1, with the cover shrinking and the list showing underneath as it closes.
3. **Seek bar with a thumb:** show a draggable thumb and a time bubble while dragging, spring back on release; scrubbing updates the time without a full state settle.
4. **Like button:** heart pops and fills with a small overshoot and colour wash; unliking collapses.
5. **Play/pause morph:** icon morphs between play and pause with a cross-rotation, not a hard swap.
6. **Artwork colour crossfade:** the ground/glow already animates 700 ms; make it follow the drag/scrub state too and animate the mini-player art on song change.
7. **List entry and reorder:** items fade/slide in staggered by a few ms on tab open; queue reorder already animates (`animateItem`), extend to the playlist.
8. **Tab indicator:** sliding indicator or shared pill under tabs, moving between positions with a spring instead of crossfading screens only.
9. **Haptic + scale pairs:** keep the tactile press scale; add haptics on like, seek and tab switch on Android.

Rule for all of the above: one shared motion spec (durations, springs, easing) in one place, respects reduced-motion/accessibility, no animation longer than ~350 ms except the ambient backdrop.

## 3. UI direction: options to pick from

The user said they do not like the UI overall and do not want endless new UIs. Pick one direction and polish it instead of adding options.

- **Option A: Studio, cleaned up.** Keep the current layout. Fix colours, scaling, motion, and tighten spacing/typography. Smallest effort, no new screens.
- **Option B: Artwork-first.** Cover plays a bigger role: Home has a large "resume" card; Now Playing is full-bleed artwork with controls over a gradient; Library rows get larger art. One layout for phone and desktop, with different column counts.
- **Option C: Make themes the product.** Keep the style knobs but present them as a small set of curated, tested looks (3 dark, 3 light) that all share one layout system; custom editor stays but fewer knobs, and every knob is verified against the screenshot matrix.

Questions before any code: which direction (A/B/C), which motion ideas matter most, and which platform is the first target (phone, Mac or both).
