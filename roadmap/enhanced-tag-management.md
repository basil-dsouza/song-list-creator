# Grooming: Enhanced Tag Management & Tag Search

> **Roadmap Item:** #3 in [Roadmap.md](../Roadmap.md)  
> **Status:** Groomed (Ready for Implementation)

---

## 1. Problem & Goal

Currently, tags are entered in `SongEditor` as a raw comma-separated string with no suggestions or deduplication, making it easy to create near-duplicates (`Christmas` vs `christmas`, or typos). In `SongSelectionList`, searching by tags is limited to a single text input that cannot show available tags or combine multiple tags cleanly. Additionally, migrated songs brought over legacy metadata values into `tags` with no bulk way to clean them up.

The goals of this feature are to:
1. Make tagging songs fast, consistent, and duplicate-free via an autocomplete **tag-chip input**.
2. Make searching/filtering songs by one or more tags effortless in both the **Song List** and the **Set List Editor**.
3. Provide a **Tag Management** screen to rename, merge, or delete tags across all songs in bulk.

---

## 2. Tag Normalization & Canonical Casing Rules

- **Whitespace:** Trim leading/trailing whitespace and collapse internal multi-space runs. Ignore empty tags.
- **Per-song deduplication:** Prevent duplicate tags on the same song (case-insensitive check).
- **Preserve original user casing:**
  - When creating a **brand-new** tag, keep the exact casing the user typed (e.g., `Christmas`, `80s`, `CCM`, `R&B`).
  - When a user enters a tag that matches an **existing** library tag case-insensitively (e.g., typing `christmas` when `Christmas` already exists), automatically snap to the existing canonical casing (`Christmas`).

---

## 3. Backend API Additions

All endpoints operate on the shared song library (and align with Roadmap Item #6 auth rules once implemented):

1. **`GET /api/songs/tags`** *(Read-only / public)*
   - Returns all distinct tags currently in use across songs, along with their song count (e.g., `[{ "name": "Christmas", "count": 14 }, ...]`), sorted alphabetically (or by count/alphabetically in UI).
   - Keeps `SongEditor` and the Tag Filter lightweight without having to fetch full song lyrics just to populate tag suggestions.
2. **`PUT /api/tags/rename`** *(or `POST /api/tags/rename` — bulk rename / merge)*
   - Payload: `{ "oldTag": "christmas", "newTag": "Christmas" }`
   - Updates every song containing `oldTag`, replacing it with `newTag`.
   - **Merge support:** If a song already contains `newTag` (case-insensitively), deduplicate cleanly instead of creating duplicate entries on that song.
   - Returns the count of updated songs.
3. **`DELETE /api/tags/{tag}`** *(or `POST /api/tags/delete` — bulk delete)*
   - Removes the specified tag from all songs that contain it.
   - Returns the count of updated songs.
4. **Save-time cleanup (`SongCreator` / `SongUpdater`):**
   - Trim whitespace and deduplicate tags case-insensitively on save.

---

## 4. UI Requirements

### 4.1 `SongEditor` — Autocomplete Tag-Chip Input
- Replace the plain comma-separated text field with an interactive **tag-chip input**:
  - Displays attached tags as removable pills (`[Christmas ×] [Movie ×]`).
  - Fetches existing tags via `GET /api/songs/tags`.
  - Typing filters a dropdown of existing tags (excluding tags already on the song) and highlights matches.
  - Pressing `Enter` or `,` (comma), or clicking a suggestion, adds the tag; if no existing tag matches, offers `"Create '<typed text>'"`.
  - Pressing `Backspace` on an empty input removes the last chip.
  - Matching an existing tag case-insensitively selects the existing canonical tag.

### 4.2 `SongSelectionList` — Search by Tags (Song List & Set List Editor)
Since `SongSelectionList` is shared by both the main **Song List** and **Set List Editor**, enhancing it improves both browsing songs and building set lists (e.g., finding all `Christmas` + `Hymn` songs for a set list):
- Keep the existing **text search bar** (Title / Tag substring search).
- Add a **compact Tag Filter dropdown/combobox** right next to the search bar:
  - Type-to-filter or scroll through existing tags (with optional song counts).
  - Selected filter tags render cleanly as removable pills below the search bar (avoiding a cluttered wall of every tag on the page).
- **Multi-tag matching logic (`AND`):**
  - Filtering by multiple tags matches songs that have **ALL** selected tags.
  - Make this explicitly clear in the UI whenever tags are selected (e.g., label `"Matching all tags:"` next to the active filter pills, plus a `"Clear"` button).
  - Combines with the text search query (both text query and all selected tags must match).

### 4.3 Tag Management Screen (Bulk Rename, Merge & Delete)
- A dedicated **Tag Management** view (hosted inside the **Admin screen** once Roadmap Item #6 is implemented; available as a dedicated management view in the meantime).
- Displays a searchable/sortable table of all existing tags with their **song count**.
- **Inline Rename / Merge:**
  - Click **Edit** on any tag to change its text (e.g., fix casing `christmas` → `Christmas`, or merge `Xmas` → `Christmas`).
  - If the target name matches another existing tag, display a clear confirmation noting that the two tags will be **merged** across `N` songs.
  - Propagates the change across all affected songs in Datastore.
- **Delete Tag:**
  - Remove a tag from all songs with a confirmation prompt showing how many songs will be updated.

---

## 5. Permissions Alignment (Roadmap Item #6)

- **Browsing & filtering by tags (`GET /api/songs/tags`):** Public / read-only.
- **Tagging songs in `SongEditor`:** Logged-in allowed editors (same as song create/edit).
- **Bulk Tag Management screen (Rename / Merge / Delete across all songs):** Admin-only (inside the Admin screen alongside Debug Tools and Keyboard Catalog management).
