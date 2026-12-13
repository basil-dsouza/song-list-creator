# Grooming: Arranger Configs (Styles, Voices & Devices)

> **Roadmap Item:** #5 in [Roadmap.md](../Roadmap.md)  
> **Status:** Groomed (Ready for Implementation)

---

## 1. Problem & Goal

Musicians using different arranger keyboards (e.g., Yamaha PSR-E583, Yamaha CVP-305, etc.) each have completely different catalogs of **Voices**, **Styles**, and **Settings**.

The goals of this feature are to:
1. Maintain a **Keyboard Catalog** of arranger keyboards and their Voices and Styles — primarily populated via **bulk JSON file upload** (generated with the help of an external AI agent from manufacturer data lists / reference sheets), with support for manual single-item additions and edits.
2. Provide a **rich search & discovery experience** over Styles and Voices so users can research and find the best match for a song based on attributes (timing, BPM range, genre/sub-genre, feel, energy/mood tags, voice type, favorites, etc.).
3. Associate **one or more Arranger Configs** with each **Song** (across different keyboards and/or multiple variations on the same keyboard) and support selecting/displaying them cleanly in **Set Lists** — including **URL-only set lists** — without making set list setup tedious.

---

## 2. Storage Architecture (Google Cloud Datastore)

This application persists data in **Google Cloud Datastore (NoSQL)** via Spring Data Cloud Datastore:
- All entities use Datastore-generated `Long` IDs (`@Id private Long id`).
- Multi-value tag fields (`energy_tags`, `tags`) map natively to `List<String>`.
- Free-form text fields (`notes`, `reference_url`) are marked `@Unindexed`.
- Small child collections (`ots_entries` inside `keyboard_style`, and `voices` inside `song_arranger_config`) are **embedded directly inside their parent entity** rather than stored in separate join tables.
- `song_arranger_config` is stored as its own Datastore entity kind (`song_arranger_configs`) so each config has a stable `Long` ID for `SetListEntry` and URL set list references, keeps song list queries lightweight, and allows reverse lookups (e.g., finding songs that use a given style or voice).

---

## 3. Part 1: Arranger Catalog Data Model

### 3.1 `keyboard` (`Keyboard`)
Represents a specific arranger keyboard model.

| Field | Required | Type | Example | Purpose |
| --- | --- | --- | --- | --- |
| `keyboard_id` | Yes | `Long` (PK) | *(Datastore ID)* | Stable unique key per model |
| `manufacturer` | No | `String` | `Yamaha` | Keeps catalog vendor-agnostic (`Yamaha`, `Korg`, `Roland`, `Casio`, etc.) |
| `model` | Yes (unique) | `String` | `PSR-E583` | Exact keyboard model name |
| `series` | No | `String` | `PSR-E` | Product line (`PSR-E`, `CVP`, `PSR-SX`, etc.) |
| `reference_url` | No | `String` (`@Unindexed`) | `https://...` | Optional link to manufacturer Data List PDF / manual |
| `notes` | No | `String` (`@Unindexed`) | — | Optional device-level notes |

---

### 3.2 `keyboard_style` (`KeyboardStyle`)
Represents an auto-accompaniment style on a specific keyboard, including embedded OTS entries.

| Field | Required | Type | Example | Purpose |
| --- | --- | --- | --- | --- |
| `keyboard_style_id` | Yes | `Long` (PK) | *(Datastore ID)* | Stable unique key per style on a specific keyboard |
| `keyboard_id` | Yes | `Long` (ref) | `5629499534213120` | References `keyboard.keyboard_id` |
| `slot_number` | No | `Integer` (nullable) | `175` | Dial or Data List number (`null` on tab-only boards) |
| `bank_category` | Yes | `String` | `Country` | On-panel category tab or Data List heading |
| `bank_page` | No | `Integer` (nullable) | `null` | Screen page inside a category tab (`null` if unpaged) |
| `name` | Yes | `String` | `Country Swing` | Exact on-screen style name |
| `style_class` | No | `String` (nullable) | `Standard` | Arrangement class (`Standard`, `Pro`, `Session`, `Pianist`, `FreePlay`) |
| `genre` | Yes | `String` | `Country` | Normalized top-level genre (cross-keyboard) |
| `sub_genre` | No | `String` (nullable) | `Country Swing` | Finer style bucket inside `genre` |
| `time_sig` | No | `String` (nullable) | `4/4` | Meter stored as free text (`4/4`, `3/4`, `6/8`, `2/4`; `null` for `FreePlay`) |
| `feel` | No | `String` (nullable) | `swing` | Rhythmic feel (`straight`, `swing`, `shuffle`, `triplet`, `half_time`) |
| `default_bpm` | No | `Integer` (nullable) | `132` | Factory tempo loaded with the style |
| `bpm_min` | No | `Integer` (nullable) | `110` | Lower comfortable tempo limit |
| `bpm_max` | No | `Integer` (nullable) | `156` | Upper comfortable tempo limit |
| `energy_tags` | No | `List<String>` | `["upbeat", "bouncy"]` | Mood, vibe, and energy tags |
| `notes` | No | `String` (`@Unindexed`) | `Good walking bass on Main B` | Free-form playing / audition notes |
| `ots_entries` | No | `List<OtsEntry>` (embedded) | *(see §3.2.1)* | Embedded One Touch Settings (OTS 1–4) |
| `favorite` | No | `Boolean` (default `false`) | `true` | Marks go-to styles for quick filtering |

#### 3.2.1 Embedded `OtsEntry` (inside `keyboard_style.ots_entries`)
Each entry represents a single voice assignment within an OTS slot. Multiple entries sharing a `slot` with different `part` values naturally support layered OTS voices (e.g., Right 1 + Right 2 on CVP / PSR-SX / Dual mode).

| Field | Required | Type | Example | Purpose |
| --- | --- | --- | --- | --- |
| `slot` | Yes | `Integer` | `1` | OTS button number (`1`–`4`) |
| `part` | No | `String` (nullable) | `R1` | Voice layer/part (`R1`, `R2`, `R3`, `L`, `Main`, `Dual`, `Split`; optional for single-voice OTS) |
| `voice_id` | No | `Long` (nullable ref) | `5634161670881280` | Resolved reference to `voice.voice_id` on the same keyboard (if matched) |
| `voice_name` | Yes | `String` | `Live! Grand Piano` | Exact voice name for direct display and resilient fallback if unmatched on import |

*Uniqueness rule within a style:* `(slot, part)` should be unique per style (or `slot` alone when `part` is omitted).

---

### 3.3 `voice` (`Voice`)
Represents a tone/instrument sound on a specific keyboard.

| Field | Required | Type | Example | Purpose |
| --- | --- | --- | --- | --- |
| `voice_id` | Yes | `Long` (PK) | *(Datastore ID)* | Stable unique key per voice on a specific keyboard |
| `keyboard_id` | Yes | `Long` (ref) | `5629499534213120` | References `keyboard.keyboard_id` (keeps each board's voices separate) |
| `slot_number` | No | `Integer` (nullable) | `1` | Panel/Data List voice number (`null` if tab-only) |
| `bank_category` | Yes | `String` | `Piano` | On-panel voice category |
| `bank_page` | No | `Integer` (nullable) | `null` | Screen page inside a category tab on paged boards (e.g., CVP) |
| `name` | Yes | `String` | `Live! Grand Piano` | Exact on-screen voice name |
| `voice_type` | No | `String` (nullable) | `Live!` | Free-text voice class (`Regular`, `Sweet!`, `Cool!`, `Live!`, `MegaVoice`, `S.Art!`) |
| `tags` | No | `List<String>` | `["warm", "ballad", "solo"]` | Mood, role, and usage tags to help search voices for songs |
| `notes` | No | `String` (`@Unindexed`) | `Rich sustain, works well for hymns` | Free-form sound character / usage notes |
| `favorite` | No | `Boolean` (default `false`) | `true` | Marks go-to voices for quick filtering |

---

## 4. Part 2: Song ↔ Arranger Config & Set List Integration

### 4.1 `song_arranger_config` (`SongArrangerConfig`)
Stored in its own Datastore entity kind (`song_arranger_configs`). A song may have **multiple** configs across different keyboards and/or multiple variations on the same keyboard. Every detail except `song_id` and `keyboard_id` is optional, so a config can be as minimal as a single Style or single Voice, or as detailed as a full multi-voice setup.

| Field | Required | Type | Example | Purpose |
| --- | --- | --- | --- | --- |
| `config_id` | Yes | `Long` (PK) | *(Datastore ID)* | Stable ID referenced by `SetListEntry` and URL set lists |
| `song_id` | Yes | `Long` (ref) | — | Owning `Song` |
| `keyboard_id` | Yes | `Long` (ref) | — | Target `Keyboard` |
| `label` | No | `String` | `Full Band` | Distinguishes multiple configs on the same keyboard (defaults to style/voice name in UI if blank) |
| `is_default` | No | `Boolean` (default `false`) | `true` | Marks the primary config for this `(song, keyboard)` pair so set lists auto-select it |
| `keyboard_style_id` | No | `Long` (nullable ref) | — | Selected `KeyboardStyle` (optional for voice-only / free-play songs) |
| `ots_slot` | No | `Integer` (nullable) | `2` | Optional starting/primary OTS button (`1`–`4`) |
| `voices` | No | `List<ConfigVoice>` (embedded) | *(see §4.1.1)* | Custom voice assignment(s) in addition to or instead of OTS |
| `tempo` | No | `String` (nullable) | `124` | Optional tempo override for this keyboard/style |
| `registration` | No | `String` (nullable) | `Bank 3 / Reg 2` | Optional Registration Memory / Bank slot reference |
| `notes` | No | `String` (`@Unindexed`) | `Intro 2 -> Main B, Main D on Chorus` | Free-form performance cues |

#### 4.1.1 Embedded `ConfigVoice` (inside `song_arranger_config.voices`)
| Field | Required | Type | Example | Purpose |
| --- | --- | --- | --- | --- |
| `part` | No | `String` (nullable) | `R1` | Voice role/layer (`R1`, `R2`, `R3`, `L`, `Main`, `Dual`, `Split`, `Verse`, `Chorus`, `Solo`) |
| `voice_id` | No | `Long` (nullable ref) | — | Reference to `voice.voice_id` on the same keyboard |
| `voice_name` | Yes | `String` | `Live! Grand Piano` | Cached display name (also permits entering a voice name not yet in catalog) |

---

### 4.2 Set List & URL-Only Set List Integration

To support multiple configs per keyboard **without** making Set List configuration tedious, Set Lists use a **two-tier default + override** model:

1. **Set List Level (`SetList.keyboardId`, optional):**
   - Pick an optional default **Keyboard** for the set list (e.g., *"Playing on PSR-E583"*).
   - Every song in the set list automatically resolves its `is_default` config for that keyboard (if a song only has 1 config for that keyboard, it is automatically treated as the default).
2. **Per-Song Level (`SetListEntry.arrangerConfigId`, optional):**
   - Each song entry can optionally specify an explicit `arrangerConfigId` to override the set list default (e.g., choosing *"Solo Piano"* instead of *"Full Band"*, or choosing *"None"*).
   - In `SetListRecord`, store a parallel `List<Long> arrangerConfigIds` (matching existing `songIds` / `transpositions` pattern, using `null` or `0` for auto/default).
3. **URL-Only Set Lists (backward-compatible):**
   - Extend the existing `songs` query parameter from `songId:transposition` to `songId:transposition[:arrangerConfigId]`.
   - Add an optional `keyboard` query parameter for the set list's default keyboard:
     ```
     /setlists/view?name=Sunday&keyboard=10&songs=101:0,102:2:5004,103:-1
     ```
   - Existing URLs without `:arrangerConfigId` or `keyboard` continue to work identically.

---

## 5. Bulk File Upload & Catalog Management

### 5.1 Defined JSON Upload Format
Bulk uploads use a documented JSON schema (kept in the repo so an external AI agent can generate valid files directly from manufacturer Data Lists):

```json
{
  "keyboard": {
    "manufacturer": "Yamaha",
    "model": "PSR-E583",
    "series": "PSR-E",
    "referenceUrl": "https://..."
  },
  "voices": [
    {
      "slotNumber": 1,
      "bankCategory": "Piano",
      "bankPage": null,
      "name": "Live! Grand Piano",
      "voiceType": "Live!",
      "tags": ["warm", "ballad", "solo"],
      "notes": "Versatile acoustic grand"
    }
  ],
  "styles": [
    {
      "slotNumber": 175,
      "bankCategory": "Country",
      "bankPage": null,
      "name": "Country Swing",
      "styleClass": "Standard",
      "genre": "Country",
      "subGenre": "Country Swing",
      "timeSig": "4/4",
      "feel": "swing",
      "defaultBpm": 132,
      "bpmMin": 110,
      "bpmMax": 156,
      "energyTags": ["upbeat", "bouncy"],
      "notes": "Good walking bass on Main B",
      "otsEntries": [
        { "slot": 1, "part": "R1", "voiceName": "Live! Grand Piano" },
        { "slot": 1, "part": "R2", "voiceName": "Strings" }
      ]
    }
  ]
}
```

### 5.2 Bulk Import Behavior
- **Voice-first resolution:** Import voices first, then import styles and auto-resolve `otsEntries[].voiceName` against the keyboard's voices to populate `voice_id` when a case-insensitive match exists, while always keeping `voice_name`.
- **Preview & Validation before commit:** Parse uploaded JSON, validate required fields, and show a summary (new vs. updated voices/styles, unresolved OTS voice names as non-blocking warnings) before persisting.
- **Safe Re-Import / Upsert:** Match existing records on the same keyboard by natural key (`slot_number` + `name`, or `bank_category` + `name` when `slot_number` is null) so re-importing an enriched file updates existing records **without** creating duplicates or breaking `voice_id` / `keyboard_style_id` references on songs.
- **Catalog Export:** Export a keyboard's catalog back to this exact JSON format for backup or AI enrichment round-trips.
- **Manual CRUD:** UI to add, edit, favorite, and delete individual Keyboards, Styles, and Voices.

---

## 6. UI & Search Flows

### 6.1 Rich Style & Voice Finder (Read-Only Browse + Embedded Picker)
- **Style Finder filters:**
  - Keyboard, `genre` / `sub_genre`, `bank_category`, `time_sig`, target BPM (`bpm_min <= target <= bpm_max`, falling back to near `default_bpm`), `feel`, `style_class`, `energy_tags`, `favorite` only toggle, and free-text search (`name`, `notes`, `sub_genre`, `ots_entries[].voice_name`).
- **Voice Finder filters:**
  - Keyboard, `bank_category`, `voice_type`, `tags`, `favorite` only toggle, and free-text search (`name`, `notes`).

### 6.2 Song Viewer Integration
- Displays an **Arranger Configs** section right below the song header (supports keyboard selector/tabs or highlighting the user's "Active Keyboard" saved in browser storage, with option to view all).
- **"+ Add / Edit Config"** modal/drawer right on `SongViewer` featuring an embedded **Style Finder** (pre-filled with the song's `timeSignature` and `tempo` when available) and **Voice Picker** scoped to the chosen keyboard.

### 6.3 Set List Editor, Add-to-Set-List Modal & Set List Viewer
- **`SetListEditor`:** Optional Set List **Keyboard** selector at the top, plus a per-song **Config** dropdown (`Auto (Keyboard Default)` / specific config / `None`) next to the transposition control.
- **`AddToSetListModal`:** Optional config selector when adding a song to a set list.
- **`SetListViewer`:** Displays a compact, scannable arranger config summary in each song's header bar (Style name + slot/bank/page, tempo, OTS/voices, registration, notes).

---

## 7. Permissions (Aligned with Roadmap Item #6)

| Capability | Unauthenticated / Public | Logged-in Allowed Editor | Admin (Spring Property) |
| --- | :---: | :---: | :---: |
| View arranger configs on Songs & Set Lists | Read-only | Read-only | Full |
| Browse & search Keyboard Style/Voice Catalog | Read-only | Read-only | Full |
| Add / edit / delete `SongArrangerConfig` on Songs | No | Yes | Yes |
| Select arranger configs in persisted Set Lists | No | Yes | Yes |
| Select arranger configs in URL-only Set Lists | Yes (stateless) | Yes | Yes |
| Manage Keyboards, Styles, Voices & Bulk JSON Upload/Export | No | No | **Yes (Admin screen only)** |

---

## 8. Implementation Split (3 Parts)

1. **Part 1 — Arranger Catalog Backend, Admin Bulk Import/Export & Catalog/Finder UI (No Song Linking):**
   - Detailed technical spec: [arranger-configs-part1-tech.md](arranger-configs-part1-tech.md)
   - Domain models & repositories (`Keyboard`, `KeyboardStyle`, `OtsEntry`, `Voice`), Cloud Datastore + InMemory repos, `/api/keyboards` + `/api/admin/keyboards` REST APIs, JSON preview/upsert/export, `/manage` Admin UI, and `/arrangers` Style/Voice Finder UI.
2. **Part 2 — External AI Agent Import Prompt & Schema Package (Done):**
   - Reusable prompt stored at [prompts/arranger-catalog-import-prompt.md](../prompts/arranger-catalog-import-prompt.md) — guides any external AI agent through inspecting arbitrary source formats, asking the human about enrichment options, chunking large catalogs into upsert-ready JSON files, and self-validating against Part 1's exact schema.
3. **Part 3 — Song & Set List Linking (`SongArrangerConfig` + UI):**
   - Detailed technical spec: [arranger-configs-part3-tech.md](arranger-configs-part3-tech.md)
   - `SongArrangerConfig` entity, hydrated DTOs & CRUD/batch-resolve endpoints, `SongViewer` display + Add/Edit modal embedding Part 1's `StyleFinder`/`VoiceFinder`, plus two-tier Set List & URL-only Set List integration (`?keyboard=...&songs=id:trans[:configId|:none]`).
