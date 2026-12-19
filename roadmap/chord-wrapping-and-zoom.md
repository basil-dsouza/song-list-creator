# Grooming: Smart Chord-Over-Lyric Wrapping & Font-Size Zoom Controls

> **Roadmap Item:** #10 in [Roadmap.md](../Roadmap.md)  
> **Status:** Completed

---

## 1. Problem & Goal

On narrower viewports (phones, small tablets, split-screen), long chord/lyric lines wrap awkwardly. Currently [LyricsDisplay.jsx](../songlistcreator-ui/src/components/LyricsDisplay.jsx) renders each `[Chord]` and its surrounding lyric text as separate flex items using `relative -top-3`:

```jsx
<div className="leading-loose mb-1 flex flex-wrap items-baseline">
    <span className="text-amber-400 font-bold mr-1 relative -top-3 text-sm">{chord}</span>
    <span className="whitespace-pre-wrap">{text}</span>
</div>
```

Because chords and words are decoupled:
- When a line wraps, a chord can orphan at the end of the previous line instead of staying above its word/syllable.
- Chords push lyric text apart horizontally rather than floating cleanly above it.
- Viewers have no in-app way to shrink text below the default size to reduce wrapping or fit more of a song on screen.

The goal is a two-part **frontend-only** improvement:
1. **Fix the root cause:** render each chord stacked directly above its attached word/syllable as an unbreakable inline unit so wrapping never breaks chord-to-lyric alignment.
2. **Add zoom controls:** lightweight `A−` / `A+` percentage controls (`60%`–`150%`, `10%` steps) on both `SongViewer` and `SetListViewer`.

---

## 2. Scope & Behavior

### Part A — Stacked Chord-Over-Lyric Wrapping (`LyricsDisplay.jsx`)

- When `lyricsOnly` is `false` and a line contains `[...]` chord tokens, parse the line into unbreakable stacked units (each rendered as an `inline-flex flex-col items-start` inside a `flex flex-wrap items-end` line container):
  - **Chord row** (top): chord symbol in `text-amber-400 font-bold` sized proportionally using `em` units (e.g., `text-[0.8em] leading-tight min-h-[1.2em] pr-1`) so it scales seamlessly with the zoom level. Empty chord row on lyric-only segments keeps baselines aligned across the line.
  - **Lyric row** (bottom): corresponding text segment with `whitespace-pre` so trailing spaces between words are preserved.
- **Edge cases to handle cleanly:**
  1. **Word-level grouping:** Keep a chord attached to the syllable/word immediately following it (e.g., `[C]Amazing` stays together as one unit and wraps together).
  2. **Mid-word chords:** For tokens like `Ama[F]zing`, render the word segments cleanly side-by-side without breaking the word across lines (or keep the chord directly above `zing` inside a `whitespace-nowrap` word wrapper so the word never splits mid-word on wrap).
  3. **Chord-only lines & consecutive chords:** Lines like `[C]   [F]   [G]   [C]` or `[C][G]` should render each chord evenly spaced with an empty lyric row (or `\u00A0`) so chords stay aligned and never collapse on top of each other.
  4. **Leading/trailing whitespace & punctuation:** Preserve indentation and spacing from the source lyrics without causing stray empty wrapped lines.
  5. **Long chord names over short syllables:** A chord like `[Cmaj7]` over `I ` must not overlap the next chord; because the chord row participates in the `inline-flex flex-col` width, spacing expands naturally to prevent collisions.
- **No change to `lyricsOnly` mode** beyond naturally inheriting the zoom `fontSize` scaling.
- **Section headings & plain lines:** Continue rendering `Chorus` / `Verse` / `Bridge` headings and chordless lines cleanly.

### Part B — Font-Size Zoom Controls (`A−` / `A+`)

- **Scale range:** `60%` to `150%` in **`10%` steps** (default: **`100%`**).
- **Controls:** Compact `A−` button, clickable percentage readout (e.g., `100%` — clicking resets to `100%` when zoom !== `100%`), and `A+` button. Disable `A−` at `60%` and `A+` at `150%`.
- **Persistence:** **In-memory React state only** — resets to `100%` on every page load. Do **not** store in `localStorage`, URL params, or Datastore (consistent with `Lyrics Only` mode).
- **Placement:**
  - **`SongViewer`:** Compact control group in the viewer's control bar alongside **Transpose** (so mobile users can easily adjust both key and text size in one place).
  - **`SetListViewer`:** Single **global** control group in the sticky header bar alongside **`Lyrics Only`**, applying to every song card in the set list at once (no per-song overrides).
- **How scaling applies:** Apply `style={{ fontSize: `${zoom}%` }}` on the `LyricsDisplay` wrapper container (removing any hardcoded pixel overrides inside `LyricsDisplay` in favor of `em` units where chords/spacing should scale proportionally).

---

## 3. UI & Accessibility Notes

- Buttons include clear `aria-label` attributes (`Decrease text size`, `Increase text size`, `Reset text size to 100%`) and `title` tooltips.
- Ensure controls stay compact and wrap gracefully on narrow mobile viewports without overflowing the sticky header in `SetListViewer`.
- Keep the percentage display `tabular-nums` / fixed min-width so buttons do not jitter horizontally when stepping from `90%` to `100%`.

---

## 4. Technical Notes

- **Frontend-only change:** No backend API, DTO, or Datastore schema changes required.
- **Files likely touched:**
  - [LyricsDisplay.jsx](../songlistcreator-ui/src/components/LyricsDisplay.jsx) — chord/lyric segment parser and stacked `inline-flex flex-col` renderer using `em`-relative chord sizing.
  - [SongViewer.jsx](../songlistcreator-ui/src/components/SongViewer.jsx) — `zoom` state (`100`), controls next to Transpose, `fontSize: ${zoom}%` on the lyrics container.
  - [SetListViewer.jsx](../songlistcreator-ui/src/components/SetListViewer.jsx) — `zoom` state (`100`), controls in the sticky header, `fontSize: ${zoom}%` on each song's lyrics container.
  - Optional small reusable component (e.g., `ZoomControls.jsx`) to avoid duplicating the `A−` / `%` / `A+` markup across both viewers.
- **Verification checklist:**
  - Narrow mobile viewport (~375px) wraps a long `[C]word ...` line with every chord locked above its exact word/syllable.
  - Mid-word chords (`Ama[F]zing`), chord-only intro lines (`[C]   [F]   [G]`), and wide chords (`[Cmaj7]`) do not collide or split words awkwardly.
  - Stepping from `100%` down to `60%` and up to `150%` scales lyrics and chords proportionally (both with chords shown and in `Lyrics Only` mode).
  - Clicking the percentage label resets to `100%`.
  - Reloading the page resets zoom back to `100%`.
