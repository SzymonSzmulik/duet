# How the Duet mockup works (for learning programming)

Open `index.html` in Chrome (double-click it). Everything is in that one file.

## The 3 languages

- **HTML** = the parts on screen. Look for `<div class="screen">` (the phone), `<aside class="panel">` (the right-hand customiser), `<div class="tour">` (the tutorial).
- **CSS** = how parts look and move. It lives in `<style>`. Values like `--accent`, `--radius`, `--font` are called **CSS variables**; changing one changes every place that uses it.
- **JavaScript** = behaviour. It lives in `<script>` at the bottom. It reads clicks/sliders, changes `state`, then calls `apply()` to write the CSS variables.

## The core idea: state -> apply()

Near the bottom of the script:

```js
const DEFAULTS = { accent:'#ececef', light:false, corners:19, ... };
let state = { ...DEFAULTS };
```

`state` is one plain object (a dictionary) holding every choice: colour, corners, cover size, background, font, cards, player background, etc.

When you move a slider, the handler updates one field and calls `apply()`:

```js
$('rCorners').oninput = e => { state.corners = +e.target.value; apply(); notifyChange('corners'); };
```

`apply()` turns `state` into CSS variables on the page root:

```js
r.setProperty('--radius', state.corners + 'px');
r.setProperty('--accent', accent);
```

CSS uses them:

```css
.resume { border-radius: var(--radius); }
```

That is why one slider changes cards, covers and buttons at once. This pattern is called **data-driven UI** or **one-way data flow**.

## Saving per person

`localStorage.setItem('duet-paper-v3', JSON.stringify(state))` saves the object as text in the browser. On load `JSON.parse` reads it back. Bump the version (`v3` -> `v4`) when defaults change and old saves should be ignored.

## Settings outside the theme

`prefs` is a second object for app behaviour: data saver, network where, streaming/download quality, Wi-Fi only, auto-download likes, stop on swipe, home sections, custom boxes. Stored under `duet-prefs-v2`.

## CSS classes toggled from JS

`screenEl.classList.toggle('cover-circle', state.coverShape === 'circle')` adds/removes a class. CSS then reacts:

```css
.screen.cover-circle .cover { border-radius: 50%; }
```

This keeps style in CSS and logic in JS.

## "Where it went" highlights

`notifyChange(key)` looks up `WHERE_MAP`: a label, a CSS selector to flash, and which screen to show (`player`, `home`, `settings`). It opens that screen, adds the `.flash` class for the outline animation, and shows the badge at the bottom (`Changed: Player background · Now Playing`).

## Loading screen and tutorial

- `setTimeout(finishLoading, 1500)` fades the loading overlay out after 1.5 s then removes it from the page.
- The tour only starts if `localStorage.getItem('duet-tutorial-version') !== '2'`. That is how everyone gets the new tour once, and why bumping the number forces it again.
- `TOUR_STEPS` is an array of steps. Each has a `title`, `body`, a `target` selector, and a `view()` function that opens the right screen. `placeTour()` measures the target with `getBoundingClientRect()` and positions the spotlight box and card.

## Gestures and animations

- Swipe-to-close player uses Pointer Events: `pointerdown` records the finger Y, `pointermove` moves the player (`transform: translateY`), `pointerup` closes it if dragged more than 110 px.
- Animations are CSS `@keyframes` (vinyl spin, heart burst, tab bounce, loading bars) and small `el.animate([...])` calls from JS.
- `prefers-reduced-motion` is not handled yet — real app should respect it for accessibility.

## Error pop-ups and codes

`showAlert(title, detail, code, actionLabel, callback, kind)` creates a pop-up in `#alerts` at the top of the phone. It is not tied to one page: errors always appear as a slide-down banner with a code and optional Retry. `ERROR_CODES` lists every code (E-DL-03 download incomplete, E-DS-01 data saver blocks video, etc.).

## Playlist migration and liking

- Like asks where: provider (`sp`/`yt`), Duet app only, or both. Choosing app/both adds "downloading" when auto-download is on.
- Migration page keeps `migSelected` (a `Set` of indexes) and `migDir`, updates the button text, and on `runMigration()` shows a result line. In the real app this would call each service's API to match and add songs.

## Files to look at in this folder

- `index.html` — everything.
- `HOW_IT_WORKS.md` — this guide.

## Next things a real app needs (not in the mockup)

- Real Android/macOS/Windows Compose screens wired to the real player.
- Network detection for data saver (Android `ConnectivityManager`; desktop uses the OS or a simple setting).
- Real download queue with retries, partial-file checks and storage checks for error codes.
- Remembering a like target per song or a global preference; syncing likes to providers.
- Real playlist migration through provider APIs (rate limits, unmatched songs show E-MIG-01).
- Android Auto simplification, Android Auto "resume where it was", and keeping playback state when connecting.
- Stop-on-swipe in Android means stopping the foreground service when the task is swiped away (`onTaskRemoved`), and not restoring a notification until the app opens again.
