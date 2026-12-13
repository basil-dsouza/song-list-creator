# Technical Grooming: Arranger Configs — Part 3 (Song & Set List Linking)

> **Parent Spec:** [arranger-configs.md](arranger-configs.md) (Roadmap Item #5)  
> **Prerequisite:** [Part 1 — Arranger Catalog & UI](arranger-configs-part1-tech.md)  
> **Scope of Part 3:** `SongArrangerConfig` aggregate & persistence, Song Viewer config management (embedding Part 1's `StyleFinder` and `VoiceFinder`), two-tier Set List & URL-only Set List integration, keyboard cascade-delete handling, and dev-only local-file seeding.

---

## 1. Domain Layer Changes (`songlistcreator-core`)

### 1.1 Aggregate Placement (`com.songlistcreator.core.domain.song`)
- `SongArrangerConfig` lives in **`com.songlistcreator.core.domain.song`** as a **separate aggregate** (not inside `domain.arranger` and not embedded inside `Song`).
- **Why:** Keeps `com.songlistcreator.core.domain.arranger` **100% standalone** with zero knowledge of songs, while matching the project's existing pattern where `SetList` references `songId` by ID across aggregates.

### 1.2 New Aggregate & Port (`com.songlistcreator.core.domain.song`)

- **`SongArrangerConfig`**
  - `Long id` *(Datastore-generated PK — referenced by `SetListEntry` and URL set lists)*
  - `Long songId` *(required)*
  - `Long keyboardId` *(required — cross-aggregate ID reference to `domain.arranger.Keyboard`)*
  - `String label` *(nullable — distinguishes multiple configs on the same keyboard, e.g., `"Full Band"`, `"Solo Piano"`)*
  - `boolean isDefault` *(at most one `true` per `(songId, keyboardId)` pair)*
  - `Long keyboardStyleId` *(nullable ref to `KeyboardStyle.id`)*
  - `Integer otsSlot` *(nullable `1`–`4`)*
  - `List<ConfigVoice> voices` *(nullable/empty embedded list)*
  - `String tempo` *(nullable — optional override for this keyboard/style)*
  - `String registration` *(nullable — e.g., `"Bank 3 / Reg 2"`)*
  - `String notes` *(nullable — free-form performance cues)*
  - `Date created`, `Date modified`

- **`ConfigVoice`** *(Value Object — parallel to `OtsEntry` and `SetListEntry`)*
  - `String part` *(nullable: `R1`, `R2`, `R3`, `L`, `Main`, `Dual`, `Split`, `Verse`, `Chorus`, `Solo`)*
  - `Long voiceId` *(nullable ref to `Voice.id`)*
  - `String voiceName` *(required — cached display name & fallback if voice is deleted or not in catalog)*

- **`SongArrangerConfigRepository`** *(Port in `com.songlistcreator.core.domain.song`)*
  - `SongArrangerConfig save(SongArrangerConfig config)`
  - `List<SongArrangerConfig> saveAll(List<SongArrangerConfig> configs)`
  - `Optional<SongArrangerConfig> findById(Long id)`
  - `List<SongArrangerConfig> findByIds(List<Long> ids)`
  - `List<SongArrangerConfig> findBySongId(Long songId)`
  - `List<SongArrangerConfig> findBySongIds(List<Long> songIds)`
  - `List<SongArrangerConfig> findByKeyboardId(Long keyboardId)`
  - `long countByKeyboardId(Long keyboardId)` *(for keyboard deletion cascade warning)*
  - `void deleteById(Long id)`
  - `void deleteBySongId(Long songId)`
  - `void deleteByKeyboardId(Long keyboardId)`

### 1.3 Extensions to Existing Set List Domain (`com.songlistcreator.core.domain.setlist`)
- **`SetList`:** Add `private Long keyboardId;` *(optional default keyboard for the set list)*.
- **`SetListEntry`:** Add `private Long arrangerConfigId;`:
  - `null` → **Auto** (resolve the song's `isDefault` config for `setList.keyboardId`, if set; if a song has only 1 config for that keyboard, treat it as default).
  - `-1L` → **None** (explicitly suppress displaying an arranger config for this song even when `setList.keyboardId` is set).
  - `> 0L` → Explicit `SongArrangerConfig.id` override.
- **`Song`:** **No schema change on `Song` itself** — configs reference `songId` from their own entity kind (`song_arranger_configs`), keeping `GET /api/songs` lightweight.

---

## 2. Application Layer (`songlistcreator-core`)

### 2.1 New Use Cases (`com.songlistcreator.core.application.song.arranger`)
All wired as `@Bean`s in `CoreConfig.java`:
- **`SongArrangerConfigDTO`** *(Hydrated read DTO to avoid N+1 frontend lookups)*:
  - `SongArrangerConfig config`
  - `String keyboardModel`, `String keyboardManufacturer`, `String keyboardSeries`
  - `KeyboardStyle style` *(resolved style with `slotNumber`, `bankCategory`, `bankPage`, `name`, `timeSig`, `defaultBpm`, `otsEntries`; `null` if voice-only or style was deleted)*
  - `List<ResolvedConfigVoice> voices` *(each `ConfigVoice` enriched with `slotNumber`, `bankCategory`, `bankPage`, `voiceType` when `voiceId` resolves; gracefully falls back to `voiceName` if voice was deleted)*
- **`SongArrangerConfigCreator`:**
  - Auto-sets `isDefault = true` if this is the **first** config for `(songId, keyboardId)`.
  - If `isDefault = true`, unsets `isDefault = false` on any existing sibling config for the same `(songId, keyboardId)`.
- **`SongArrangerConfigUpdater`:**
  - Enforces the single-default invariant per `(songId, keyboardId)` and preserves `created`.
- **`SongArrangerConfigDeleter`:**
  - Deletes config by `id`.
- **`SongArrangerConfigsProvider`:**
  - `List<SongArrangerConfigDTO> getConfigsForSong(Long songId)` — batch-hydrates keyboard, style, and voice metadata.
  - `Map<Long, SongArrangerConfigDTO> resolveForSetList(Long defaultKeyboardId, List<SetListEntry> entries)` — single batched resolution for both persisted set lists (`SetListSongsProvider`) and URL-only set lists (`POST /api/arranger-configs/resolve`).

### 2.2 Updates to Existing Use Cases
- **`SongDeleter`:** Cascade-delete all `SongArrangerConfig` records for the deleted `songId`.
- **`KeyboardDeleter` (Application Layer):** Cascade-delete `SongArrangerConfig` records referencing the deleted `keyboardId` (alongside its styles and voices) — **never deleting any `Song` records**. `Keyboard` summary / usage check reports how many song configs will be deleted so the `/manage` UI warns the admin before confirming.
- **`SetListSongDTO`:** Add `private SongArrangerConfigDTO arrangerConfig;` *(nullable)*.
- **`SetListSongsProvider`:** Call `SongArrangerConfigsProvider.resolveForSetList(setList.getKeyboardId(), setList.getSongs())` in a single batch and attach each song's resolved config to `SetListSongDTO`.
- **`SetListSongAdder`:** Accept optional `Long arrangerConfigId` when adding a song via `AddToSetListModal`.
- **`SetListUpdater`:** Preserve/update `setList.keyboardId` and `SetListEntry.arrangerConfigId`.

---

## 3. Database & Infrastructure Layer (`songlistcreator-appengine`)

### 3.1 New Datastore Entity (`com.songlistcreator.appengine.domain.SongArrangerConfigRecord`)
- `@Entity(name = "song_arranger_configs")`
- **Indexed fields:** `id`, `song_id`, `keyboard_id`
- **`@Unindexed` fields:** `label`, `is_default`, `keyboard_style_id`, `ots_slot`, `voices` *(embedded `List<ConfigVoiceRecord>`)*, `tempo`, `registration`, `notes`, `created`, `modified`.
- **Dual-profile repositories:**
  - `@Profile("!local")`: `AppEngineSongArrangerConfigRepository` wrapping `SongArrangerConfigRecordRepository extends DatastoreRepository<SongArrangerConfigRecord, Long>` (chunked batch deletes for `deleteByKeyboardId`)
  - `@Profile("local")`: `InMemorySongArrangerConfigRepository` (`ConcurrentHashMap` + `AtomicLong`)

### 3.2 Backward-Compatible Update to `SetListRecord`
- Add `@Field(name = "keyboard_id") private Long keyboardId;` *(nullable)*.
- Add `@Field(name = "arranger_config_ids") private List<Long> arrangerConfigIds;` *(parallel to `songIds` and `transpositions`)*.
- **Null-safe Datastore encoding:** Store `0L` in Datastore for `Auto` (`SetListEntry.arrangerConfigId == null`), `-1L` for explicit `None`, and `> 0L` for an explicit config ID — avoiding `null` elements inside a Datastore `List<Long>`. Existing `setlists` records where `arrangerConfigIds` is `null` or shorter default cleanly to `Auto` (`null`).

---

## 4. Significant REST APIs

### 4.1 Song Arranger Config API — `SongArrangerConfigController`
| Method | Endpoint | Access (once Item #6 lands) | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/songs/{songId}/arranger-configs` | Public | List hydrated `SongArrangerConfigDTO`s for a song |
| `POST` | `/api/songs/{songId}/arranger-configs` | Allowed Editor / Admin | Create a new arranger config on a song |
| `PUT` | `/api/songs/{songId}/arranger-configs/{configId}` | Allowed Editor / Admin | Update an existing song arranger config |
| `DELETE` | `/api/songs/{songId}/arranger-configs/{configId}` | Allowed Editor / Admin | Delete a song arranger config |
| `POST` | `/api/arranger-configs/resolve` | Public | Batch-resolve configs for URL-only set lists (`{ keyboardId, entries: [{ songId, arrangerConfigId }] }`) |

### 4.2 Extensions to Existing Controllers
- **`SetListController` (`/api/setlists`):**
  - `POST /api/setlists` & `PUT /api/setlists/{id}` — Accept/return `keyboardId` and `songs[].arrangerConfigId`.
  - `POST /api/setlists/{id}/songs/{songId}` — Accept optional `arrangerConfigId` query param (or JSON body) for `AddToSetListModal`.
  - `GET /api/setlists/{id}/songs` — Returns `SetListSongDTO` with hydrated `arrangerConfig`.
- **`ArrangerAdminController` (`/api/admin/keyboards`):**
  - `GET /api/admin/keyboards/{id}/usage` *(or `songConfigCount` on `GET /api/keyboards`)* — Returns count of `SongArrangerConfig`s linked to this keyboard so `/manage` can display a clear cascade-delete warning before calling `DELETE /api/admin/keyboards/{id}`.

---

## 5. URL-Only Set List Format (Backward-Compatible)

- **Existing format:** `/setlists/view?name=Sunday&songs=101:0,102:2,103:-1`
- **Extended format:** `/setlists/view?name=Sunday&keyboard=10&songs=101:0,102:2:5004,103:-1:none`
  - Optional `keyboard` param sets the default `keyboardId`.
  - Per-song entry `songId:transposition[:configToken]`:
    - Omitted → `Auto` (`arrangerConfigId = null`)
    - Positive integer (e.g., `5004`) → explicit `SongArrangerConfig.id`
    - `none` → explicit `None` (`arrangerConfigId = -1L`)
- `SetListViewer` resolves all URL set list song configs in **one** `POST /api/arranger-configs/resolve` call.

---

## 6. Frontend UI Changes (`songlistcreator-ui`)

1. **`SongViewer.jsx` + `SongArrangerConfigModal.jsx`:**
   - **Keyboard Selector (persisted in `localStorage`):** At the `SongViewer` level, provide a selector to choose the active **Keyboard** (all available keyboards) or **"No Keyboard / Hide Arranger Config"**, saved to `localStorage` (e.g., `slc_selected_keyboard`) so each device remembers the musician's preference.
   - Displays the matching config(s) for the selected keyboard below the song header (label/default badge, style `#slot Name (Bank, Pg X)`, tempo override, OTS slot / custom voices, registration, notes) with `+ Add Config`, `Edit`, and `Delete` actions. (If `"No Keyboard"` is selected, keeps the arranger section collapsed/hidden.)
   - `SongArrangerConfigModal.jsx` lets editors choose a Keyboard, enter an optional `label` + `isDefault`, pick a Style via **embedded Part 1 `StyleFinder`** (auto-prefilled with `song.timeSignature` and numeric BPM parsed from `song.tempo` when present) or choose *"No Style (Voice-only)"*, pick an optional `otsSlot` (`1`–`4`), add custom `voices[]` via **embedded Part 1 `VoiceFinder`** + `part` role (or free-text voice name), and enter optional `tempo`, `registration`, and `notes`.
2. **`SetListEditor.jsx`:**
   - Add optional **Default Keyboard** selector near the Set List name input.
   - Add a compact **Arranger Config** dropdown on each selected song row next to transposition (`Auto (Default)` / attached configs for that song / `None`).
   - Update `handleOpenAsUrl` and URL query parsing to read/write `keyboard` and `:configId` / `:none`.
3. **`AddToSetListModal.jsx`:**
   - Fetch the song's configs on open; if at least one exists, show an optional small config selector (`Auto (Set List Default)` / specific config / `None`) before clicking a set list.
4. **`SetListViewer.jsx`:**
   - Render a clean, compact arranger config strip in each song card's header (hidden when no config resolves).
   - **Combined with `"Lyrics Only"` Toggle (Item #2):** When the viewer toggles **`Lyrics Only`** ON, **both chords AND arranger config strips are hidden** so singers get a completely clean lyrics view.
   - For URL-only set lists, batch-resolve configs via `POST /api/arranger-configs/resolve`.
5. **`ArrangerManager.jsx` (`/manage`):**
   - When deleting a Keyboard that has linked `SongArrangerConfig`s, show a clear confirmation warning stating how many song arranger configs will be cascade-deleted (explicitly noting that the songs themselves will **not** be deleted), and cascade-delete on confirmation.

---

## 7. Dev-Only Local-File Seeding (`local` Profile Only — Hidden in Production)

- Add a local JSON seed file at `songlistcreator-appengine/src/main/resources/dev-seed/song-arranger-configs-seed.json` (editable locally to supply realistic sample configs mapping song titles → keyboard model + style name + OTS/voices + registration + notes).
- Expose a `@Profile("local")`-only endpoint (`POST /api/admin/dev/seed-song-arranger-configs`) and trigger button in `/manage` → **Debug / Test Tools** (strictly hidden in production) that resolves matching seeded songs, keyboards, styles, and voices by name and creates sample `SongArrangerConfig`s cleanly.

---

## 8. Confirmed Part 3 Decisions

1. **Keyboard Delete Behavior:** Warn admin of cascade deletion count; on confirmation, cascade-delete the keyboard's `SongArrangerConfig`s (plus styles & voices) while leaving all `Song` records intact.
2. **Song Viewer Keyboard Selection:** Provide a Keyboard selector (including a `"No Keyboard"` option) persisted in `localStorage` per device.
3. **Lyrics Only Toggle Integration:** Combine arranger config visibility with Item #2's toggle (named **`Lyrics Only`**) in `SetListViewer`.
4. **Domain Boundary:** `SongArrangerConfig` is a separate aggregate under `com.songlistcreator.core.domain.song`, keeping `com.songlistcreator.core.domain.arranger` 100% standalone.
5. **Dev Seeding:** Support dev-only seeding from local JSON file(s) under `dev-seed/` (strictly `@Profile("local")` / hidden in production).
