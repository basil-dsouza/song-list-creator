# Grooming: Song Attribute — Tempo & Time Signature

> **Roadmap Item:** #4 in [Roadmap.md](../Roadmap.md)  
> **Status:** Groomed (Ready for Implementation)

---

## 1. Problem & Goal

Songs currently store `timeSignature` in the backend domain/Datastore model and render it in `SetListViewer`, but there is no way to enter or edit `timeSignature` in `SongEditor` and it is not displayed in `SongViewer`. Meanwhile, `tempo` is not modeled anywhere in the system yet.

The goal is to add **Tempo** end-to-end and surface **Time Signature** cleanly across editing and viewing flows, without cluttering the Song List / Picker.

---

## 2. Data Model & Backend Changes

### 2.1 `Song` (`songlistcreator-core`) & `SongRecord` (`songlistcreator-appengine`)
- **`tempo` (New):**
  - Add `private String tempo;` to `Song.java` and `SongRecord.java` (mapped in `toDomain()` and `fromDomain()`).
  - Stored as optional **free text** (e.g., `"120"`, `"120 BPM"`, `"Slow"`, `"95-100"`).
  - Trim whitespace on save; treat blank strings as empty/`null`.
- **`timeSignature` (Existing):**
  - Already present on `Song.java` (`timeSignature`) and `SongRecord.java` (`@Field(name = "time_signature")`). No schema change required.
- **`rhythm` (Excluded):**
  - Do **not** expose or modify `rhythm` as part of this item (tracked separately for potential removal under Roadmap Item #8).

### 2.2 Preserve Untouched Fields on Update
- Currently `SongUpdater.updateSong(...)` replaces the entire `Song` entity with the incoming payload, meaning fields not present in `SongEditor` (such as `genre`, `referenceUrl`, `rhythm`) get overwritten with `null` on edit.
- Preserve untouched fields from the existing `Song` record in `SongUpdater` when not explicitly managed by the editor (or carry them safely through update) so editing a song never silently clears unrelated metadata.

---

## 3. UI Requirements

### 3.1 `SongEditor`
- Add optional **`Time Signature`** and **`Tempo`** inputs to the song metadata section (cleanly grouped alongside `Key`).
- **`Time Signature` input:**
  - Free-text input with preset suggestions via `<datalist>`: **`1/2`**, **`2/4`**, **`3/4`**, **`6/8`**, **`4/4`**.
  - Allows selecting a preset or typing any custom value; completely optional.
- **`Tempo` input:**
  - Free-text input (e.g., placeholder `"e.g. 120 BPM, Slow"`); completely optional.
- Load existing `timeSignature` and `tempo` values when editing an existing song, and include them in the `POST` / `PUT` payload.

### 3.2 `SongViewer`
- Display `Time: {song.timeSignature}` and `Tempo: {song.tempo}` in the song header metadata area.
- Display `tempo` **literally** as entered (do **not** auto-append `"BPM"`).
- **Hide each label completely when empty/null.**

### 3.3 `SetListViewer`
- `Time: {actualSong.timeSignature}` is already displayed in the song card header (hidden when empty).
- Add `Tempo: {actualSong.tempo}` right alongside it, displayed literally as entered and **hidden when empty/null**.

### 3.4 `SongSelectionList` (Song List & Set List Song Picker)
- **Out of scope / intentionally excluded:** Do **not** display `tempo` or `timeSignature` badges on song list cards to avoid overcrowding the list.
