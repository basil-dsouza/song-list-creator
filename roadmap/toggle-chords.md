# Grooming: "Lyrics Only" Mode (Toggle Chords & Arranger Visibility)

> **Roadmap Item:** #2 in [Roadmap.md](../Roadmap.md)  
> **Status:** Groomed (Ready for Implementation)

---

## 1. Problem & Goal

Musicians and singers often view the same set list from different devices: instrumentalists need chords (and arranger settings) alongside the lyrics, while singers (or vocal-only rehearsals) prefer clean lyrics without musical clutter.

The goal is to provide a simple, on-the-fly **`Lyrics Only`** toggle in the **Set List Viewer** so anyone viewing a set list (saved or URL-only) can switch to a clean lyrics-only view for the entire set list.

---

## 2. Scope & Behavior

- **Where it applies:** **`SetListViewer` only** (both persisted set lists `/setlists/:id` and URL-only set lists `/setlists/view`). Not required on `SongViewer`.
- **Granularity:** Applies to the **entire set list** at once (no per-song overrides).
- **Default state:** **`Lyrics Only` OFF** (i.e., chords shown by default) every time a set list is opened.
- **No persistence:** Purely local React component state — **do not** store in `localStorage`, **do not** encode in URL query parameters, and **do not** persist to Datastore.
- **Combined with Arranger Configs (Item #5 Part 3):** When **`Lyrics Only`** is enabled, **both chords AND arranger config strips** are hidden on every song card in `SetListViewer`.

---

## 3. UI Placement

- Place a compact **`Lyrics Only`** toggle button/switch in `SetListViewer`'s **sticky top header bar** alongside the existing actions (`Copy Link`, `Save to Account`, `Edit List`, `Set Lists`).
- Because the header is sticky on larger viewports and at the top on mobile, users can flip between chords and lyrics-only cleanly without losing their place.

---

## 4. Lyrics Rendering Rules (When Chords Are Hidden)

1. **Strip `[...]` chord tokens:**
   - Consistent with [LYRICS_FORMAT.md](../LYRICS_FORMAT.md) (only chords belong inside `[]`, while section headers are unbracketed text such as `Chorus`, `Verse`, `Bridge`), strip all `[...]` tokens when `showChords` is `false`.
2. **Collapse chord-only lines:**
   - Lines that contain **only** chord tokens and whitespace (e.g., `[C]   [F]   [G]   [C]` for intros/turnarounds/instrumental breaks) must be **omitted/collapsed** when chords are hidden so singers don't see awkward blank gaps.
   - **Preserve intentional blank lines** (lines that were already empty/whitespace-only in the source lyrics) so stanza/verse breaks remain intact.
   - **Preserve section headers** (`Chorus`, `Verse`, `Bridge`, etc.) and any line containing non-chord text.
3. **Whitespace cleanup:**
   - Clean up extra spaces left behind on lyric lines after removing inline chords (e.g., trimming trailing spaces and collapsing accidental multi-space runs created by spaced chords) so lyrics read naturally.
4. **Compact line spacing:**
   - When chords are **visible**, keep the generous line height (`leading-loose` / `leading-8`) needed for floating chords above the text.
   - When chords are **hidden**, switch to tighter, natural line spacing (e.g., `leading-relaxed` / `leading-normal` with reduced vertical margin) so significantly more lyrics fit on mobile/tablet screens without scrolling.

---

## 5. Optional Polish *(Agent Judgment Call)*

- **Song Card Chord Metadata (`Key:` and `Transposed +X` badges):**
  - When chords are hidden in `SetListViewer`, consider hiding the `Key:` and `Transposed +X` badges in each song card's header to keep the lyrics-only view clean.
  - **Note for implementing agent:** This is explicitly **optional** — evaluate whether it adds clean value relative to the complexity/layout shift, and skip if unnecessary.

---

## 6. Technical & Refactoring Notes

- **Shared Component Extraction:** Currently `SongViewer.jsx` and `SetListViewer.jsx` have slightly different duplicate `renderLyrics` implementations. Extract a single reusable component (e.g., `songlistcreator-ui/src/components/LyricsDisplay.jsx`) accepting `{ lyrics, showChords = true }`:
  - `SetListViewer` passes `showChords={showChords}`.
  - `SongViewer` uses the shared component with default `showChords={true}` (no toggle UI added to `SongViewer`).
- **Frontend-only change:** No backend API or Datastore schema changes are required.
