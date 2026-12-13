# Technical Grooming: Arranger Configs — Part 1 (Arranger Catalog & UI)

> **Parent Spec:** [arranger-configs.md](arranger-configs.md) (Roadmap Item #5)  
> **Scope of Part 1:** Keyboard, Style (with embedded OTS), and Voice domain model, Cloud Datastore + InMemory persistence, REST APIs, JSON Bulk Import/Export, Admin management UI (`/manage`), and public Read-Only Style/Voice Finder UI (`/arrangers`).  
> **Explicitly Out of Scope for Part 1:** Any `Song` / `SetList` entity changes, `SongArrangerConfig`, or Song/Set List UI changes (covered in **Part 3**). AI prompt engineering for generating JSON import files from manufacturer Data Lists is covered in **Part 2**.

---

## 1. Architectural Alignment with Existing Codebase

All new code follows the project's DDD / Hexagonal Architecture ([ARCHITECTURE.md](../ARCHITECTURE.md)):

| Layer | Module & Package | Existing Pattern | Part 1 Equivalent |
| --- | --- | --- | --- |
| Domain Entities & Ports | `songlistcreator-core` → `...core.domain.<agg>` | `domain.song.Song`, `SongRepository`; `domain.setlist.SetList`, `SetListEntry`, `SetListRepository` | `domain.arranger.Keyboard`, `KeyboardStyle`, `OtsEntry`, `Voice`, `KeyboardRepository`, `KeyboardStyleRepository`, `VoiceRepository` |
| Application Use Cases | `songlistcreator-core` → `...core.application.<agg>.<op>` | `SongCreator`, `SongUpdater`, `SongsProvider`, `SetListDeleter` (pure Java, no Spring) | `KeyboardCreator`, `KeyboardsProvider`, `KeyboardStyleUpdater`, `ArrangerCatalogImporter`, `ArrangerCatalogExporter`, etc. |
| Datastore Records | `songlistcreator-appengine` → `...appengine.domain` | `SongRecord` (`@Entity("songs")`), `SetListRecord` (`@Entity("setlists")`) with `toDomain()` / `fromDomain()` | `KeyboardRecord` (`@Entity("keyboards")`), `KeyboardStyleRecord` (`@Entity("keyboard_styles")`), `VoiceRecord` (`@Entity("voices")`) |
| Spring Data Repos | `songlistcreator-appengine` → `...appengine.repository` | `SongRecordRepository extends DatastoreRepository<SongRecord, Long>` | `KeyboardRecordRepository`, `KeyboardStyleRecordRepository`, `VoiceRecordRepository` |
| Repository Adapters | `songlistcreator-appengine` → `...appengine.repository` | `AppEngineSongRepository` (`@Profile("!local")`) + `InMemorySongRepository` (`@Profile("local")`) | `AppEngine*Repository` (`@Profile("!local")`) + `InMemory*Repository` (`@Profile("local")`) for all 3 repos |
| Bean Wiring | `songlistcreator-appengine` → `...appengine.config` | `CoreConfig.java` `@Bean` methods | Wire all new arranger use cases in `CoreConfig.java` |
| REST Controllers | `songlistcreator-appengine` → `...appengine.controller` | `SongController`, `SetListController` | `ArrangerCatalogController` (public reads) + `ArrangerAdminController` (admin writes/import/export) |
| Frontend UI | `songlistcreator-ui/src/components/` | React + Tailwind (`glass-panel`, `btn-primary`, `input-field`) + Axios | `ArrangerCatalog.jsx`, `StyleFinder.jsx`, `VoiceFinder.jsx`, `ManagePage.jsx`, `ArrangerManager.jsx` |

---

## 2. Domain Layer (`songlistcreator-core`)

Package: `com.songlistcreator.core.domain.arranger`  
All domain models use Lombok (`@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`) and `Long id` (consistent with `Song` and `SetList`).

### 2.1 Entities & Value Objects

- **`Keyboard`**
  - `Long id`
  - `String manufacturer` *(nullable, e.g., `"Yamaha"`)*
  - `String model` *(required, unique case-insensitively, e.g., `"PSR-E583"`)*
  - `String series` *(nullable, e.g., `"PSR-E"`)*
  - `String referenceUrl` *(nullable)*
  - `String notes` *(nullable)*
  - `Date created`, `Date modified`

- **`KeyboardStyle`**
  - `Long id`
  - `Long keyboardId` *(required)*
  - `Integer slotNumber` *(nullable)*
  - `String bankCategory` *(required)*
  - `Integer bankPage` *(nullable)*
  - `String name` *(required)*
  - `String styleClass` *(nullable)*
  - `String genre` *(required)*
  - `String subGenre` *(nullable)*
  - `String timeSig` *(nullable)*
  - `String feel` *(nullable)*
  - `Integer defaultBpm` *(nullable)*
  - `Integer bpmMin` *(nullable)*
  - `Integer bpmMax` *(nullable)*
  - `List<String> energyTags` *(nullable/empty)*
  - `String notes` *(nullable)*
  - `List<OtsEntry> otsEntries` *(nullable/empty)*
  - `boolean favorite`

- **`OtsEntry`** *(Value Object — parallel to `SetListEntry`)*
  - `int slot` *(1–4)*
  - `String part` *(nullable: `R1`, `R2`, `R3`, `L`, `Main`, `Dual`, `Split`)*
  - `Long voiceId` *(nullable — resolved ref to `Voice.id` on the same keyboard)*
  - `String voiceName` *(required)*

- **`Voice`**
  - `Long id`
  - `Long keyboardId` *(required)*
  - `Integer slotNumber` *(nullable)*
  - `String bankCategory` *(required)*
  - `Integer bankPage` *(nullable)*
  - `String name` *(required)*
  - `String voiceType` *(nullable)*
  - `List<String> tags` *(nullable/empty)*
  - `String notes` *(nullable)*
  - `boolean favorite`

### 2.2 Repository Interfaces (Ports)

- **`KeyboardRepository`**
  - `Keyboard save(Keyboard keyboard)`
  - `Optional<Keyboard> findById(Long id)`
  - `Optional<Keyboard> findByModelIgnoreCase(String model)` *(for uniqueness & import upsert)*
  - `List<Keyboard> findAll()`
  - `void deleteById(Long id)`

- **`KeyboardStyleRepository`**
  - `KeyboardStyle save(KeyboardStyle style)`
  - `List<KeyboardStyle> saveAll(List<KeyboardStyle> styles)` *(supports chunked batch writes on bulk import)*
  - `Optional<KeyboardStyle> findById(Long id)`
  - `List<KeyboardStyle> findByKeyboardId(Long keyboardId)`
  - `void deleteById(Long id)`
  - `void deleteByKeyboardId(Long keyboardId)`

- **`VoiceRepository`**
  - `Voice save(Voice voice)`
  - `List<Voice> saveAll(List<Voice> voices)` *(supports chunked batch writes on bulk import)*
  - `Optional<Voice> findById(Long id)`
  - `List<Voice> findByKeyboardId(Long keyboardId)`
  - `void deleteById(Long id)`
  - `void deleteByKeyboardId(Long keyboardId)`

---

## 3. Application Layer (`songlistcreator-core`)

Package root: `com.songlistcreator.core.application.arranger`  
All classes use natural action-oriented names and are wired via `CoreConfig.java`.

### 3.1 CRUD Use Cases
- **Keyboard:** `keyboard.create.KeyboardCreator`, `keyboard.update.KeyboardUpdater`, `keyboard.get.KeyboardProvider`, `keyboard.list.KeyboardsProvider`, `keyboard.delete.KeyboardDeleter` *(cascades deletion to styles & voices for that keyboard)*
- **Style:** `style.create.KeyboardStyleCreator`, `style.update.KeyboardStyleUpdater`, `style.list.KeyboardStylesProvider`, `style.delete.KeyboardStyleDeleter`
- **Voice:** `voice.create.VoiceCreator`, `voice.update.VoiceUpdater`, `voice.list.VoicesProvider`, `voice.delete.VoiceDeleter`

### 3.2 Bulk Import & Export Use Cases (`application.arranger.catalog`)
- **`ArrangerCatalogPayload`** *(pure Java DTO)*
  - `Keyboard keyboard` *(required; `model` mandatory)*
  - `List<Voice> voices` *(optional — supports voice-only, style-only, or combined uploads)*
  - `List<KeyboardStyle> styles` *(optional)*
- **`ArrangerImportPreview`** *(pure Java DTO)*
  - `String keyboardAction` (`"CREATE"` or `"UPDATE"`)
  - `int voicesToCreate`, `int voicesToUpdate`
  - `int stylesToCreate`, `int stylesToUpdate`
  - `List<String> warnings` *(e.g., unresolved `otsEntries[].voiceName` — non-blocking)*
  - `List<String> errors` *(e.g., missing required `model`/`name`/`bankCategory`/`genre`, invalid OTS slot — blocks commit)*
- **`ArrangerCatalogImporter`**
  - `ArrangerImportPreview preview(ArrangerCatalogPayload payload)` — validates and computes exact upsert diff without writing.
  - `ArrangerImportPreview commit(ArrangerCatalogPayload payload)` — performs the upsert (both `voices` and `styles` arrays are optional, supporting combined or split/partial uploads without wiping omitted lists):
    1. Lookup keyboard by `model` (case-insensitive): create or update metadata while preserving `id`.
    2. If `voices` provided: load existing voices for keyboard, match by natural key (**`slotNumber`** when present, otherwise case-insensitive **`(bankCategory, name)`** for tab-only boards), preserve `id` & `favorite` flag on update, batch `saveAll`.
    3. Build a `Map<String, Long>` of `voice.name.toLowerCase() -> voice.id` across **all** voices on the keyboard (existing + newly imported).
    4. If `styles` provided: load existing styles for keyboard, match by natural key (**`slotNumber`** when present, otherwise case-insensitive **`(bankCategory, name)`**), preserve `id` & `favorite` flag on update, resolve each `otsEntry.voiceName` to `voiceId` when matched (leaving `voiceId = null` + logging warning if unmatched), batch `saveAll`.
- **`ArrangerCatalogExporter`**
  - `Optional<ArrangerCatalogPayload> export(Long keyboardId)` — loads keyboard + sorted voices + sorted styles for download.

---

## 4. Database & Infrastructure Layer (`songlistcreator-appengine`)

### 4.1 Cloud Datastore Entity Mapping (`com.songlistcreator.appengine.domain`)

| Record Class | Datastore Kind | Indexed Fields | `@Unindexed` Fields *(reduces write cost & avoids index limits)* |
| --- | --- | --- | --- |
| `KeyboardRecord` | `keyboards` | `id`, `model` | `manufacturer`, `series`, `reference_url`, `notes`, `created`, `modified` |
| `KeyboardStyleRecord` | `keyboard_styles` | `id`, `keyboard_id` | `slot_number`, `bank_category`, `bank_page`, `name`, `style_class`, `genre`, `sub_genre`, `time_sig`, `feel`, `default_bpm`, `bpm_min`, `bpm_max`, `energy_tags`, `notes`, `ots_entries`, `favorite` |
| `VoiceRecord` | `voices` | `id`, `keyboard_id` | `slot_number`, `bank_category`, `bank_page`, `name`, `voice_type`, `tags`, `notes`, `favorite` |

> **Why minimal indexing on `keyboard_styles` and `voices`?**  
> All reads fetch by `keyboard_id` (a few hundred records per keyboard) and filter **client-side** in React (identical to `SongSelectionList.jsx`). Marking non-queried columns `@Unindexed` reduces Datastore write ops by ~80% during bulk imports, avoids per-entity index caps (especially on `energy_tags` and embedded `ots_entries`), and eliminates the need for composite Datastore indexes.

> **Embedded `OtsEntryRecord`:**  
> `KeyboardStyleRecord` embeds `List<OtsEntryRecord> otsEntries` (`slot`, `part`, `voiceId`, `voiceName`) using Spring Data Cloud Datastore's native embedded entity list support (marked `@Unindexed`).

### 4.2 Datastore Batch Commit Chunking (500-Entity Limit)
- Cloud Datastore rejects batch commits exceeding **500 entities** per request.
- `AppEngineVoiceRepository.saveAll(...)` and `AppEngineKeyboardStyleRepository.saveAll(...)` (and `deleteByKeyboardId`) **must chunk operations into batches of ≤ 400 entities** so importing keyboards with 800–1,500 voices never fails.

### 4.3 Dual-Profile Repositories (`com.songlistcreator.appengine.repository`)
- `@Profile("!local")` (Datastore): `AppEngineKeyboardRepository`, `AppEngineKeyboardStyleRepository`, `AppEngineVoiceRepository` wrapping `KeyboardRecordRepository`, `KeyboardStyleRecordRepository`, `VoiceRecordRepository`.
- `@Profile("local")` (In-Memory): `InMemoryKeyboardRepository`, `InMemoryKeyboardStyleRepository`, `InMemoryVoiceRepository` (`ConcurrentHashMap` + `AtomicLong`), ensuring `mvn spring-boot:run -Dspring-boot.run.profiles=local` continues working with zero Datastore setup.

---

## 5. Significant REST APIs

Routes are split from day one into **public read-only** and **admin write/import/export** controllers so Roadmap Item #6 (Auth) can lock down `/api/admin/**` with zero route changes.

### 5.1 Public Read-Only & Authenticated Favorite API — `ArrangerCatalogController` (`/api/keyboards`)
| Method | Endpoint | Access (once Item #6 lands) | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/keyboards` | Public | List all keyboards (with `styleCount` and `voiceCount` summary fields) |
| `GET` | `/api/keyboards/{id}` | Public | Get a single keyboard |
| `GET` | `/api/keyboards/{id}/styles` | Public | Get all styles (with embedded OTS) for a keyboard |
| `GET` | `/api/keyboards/{id}/voices` | Public | Get all voices for a keyboard |
| `PUT` | `/api/keyboards/{id}/styles/{styleId}/favorite` | Any logged-in user | Toggle `favorite` (`{ "favorite": true\|false }`) directly from `/arrangers` *(uses `PUT` to match `WebConfig` CORS methods)* |
| `PUT` | `/api/keyboards/{id}/voices/{voiceId}/favorite` | Any logged-in user | Toggle `favorite` (`{ "favorite": true\|false }`) directly from `/arrangers` |

### 5.2 Admin Management & Bulk API — `ArrangerAdminController` (`/api/admin/keyboards`)
| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/admin/keyboards` | Create a keyboard manually |
| `PUT` | `/api/admin/keyboards/{id}` | Update keyboard metadata |
| `DELETE` | `/api/admin/keyboards/{id}` | Delete keyboard (cascades styles & voices) |
| `POST` | `/api/admin/keyboards/{id}/styles` | Add a single style |
| `PUT` | `/api/admin/keyboards/{id}/styles/{styleId}` | Update a single style (including OTS & `favorite`) |
| `DELETE` | `/api/admin/keyboards/{id}/styles/{styleId}` | Delete a single style |
| `POST` | `/api/admin/keyboards/{id}/voices` | Add a single voice |
| `PUT` | `/api/admin/keyboards/{id}/voices/{voiceId}` | Update a single voice (including `favorite`) |
| `DELETE` | `/api/admin/keyboards/{id}/voices/{voiceId}` | Delete a single voice |
| `POST` | `/api/admin/keyboards/import/preview` | Validate JSON catalog payload & return `ArrangerImportPreview` (no DB writes) |
| `POST` | `/api/admin/keyboards/import` | Commit bulk JSON catalog upsert & return summary |
| `GET` | `/api/admin/keyboards/{id}/export` | Download keyboard catalog as pretty-printed JSON (`<model>-catalog-YYYY-MM-DD.json`) |

---

## 6. Frontend UI Scope (Part 1 — No Song/SetList Changes)

### 6.1 Public Read-Only Catalog & Finder (`/arrangers`)
- **Top Nav Link:** Add **Arrangers** (`/arrangers`) to the main navigation bar (desktop & mobile menu) alongside `Songs` and `Set Lists`.
- **`ArrangerCatalog.jsx`**: Keyboard selector dropdown + **Styles** / **Voices** tab toggle.
- **`StyleFinder.jsx`** *(designed as a reusable component for Part 3 embedding)*:
  - Client-side instant filtering by: `genre`, `subGenre`, `bankCategory`, `timeSig`, target BPM (`bpmMin <= target <= bpmMax`, falling back to `±15` around `defaultBpm`), `feel`, `styleClass`, `energyTags`, `favorite` toggle, and free-text search (`name`, `notes`, `subGenre`, `otsEntries[].voiceName`).
  - Displays panel location (`#slot` / `bankCategory` / `Page X`), timing, BPM range, feel, tags, notes, and expandable/inline OTS 1–4 breakdown grouped by slot + part.
  - Inline **Favorite (star)** toggle button calling `PUT /api/keyboards/{id}/styles/{styleId}/favorite` (enabled for any logged-in user once Item #6 lands; open until then).
- **`VoiceFinder.jsx`** *(reusable for Part 3 embedding)*:
  - Client-side instant filtering by: `bankCategory`, `voiceType`, `tags`, `favorite` toggle, and free-text search (`name`, `notes`).
  - Inline **Favorite (star)** toggle button calling `PUT /api/keyboards/{id}/voices/{voiceId}/favorite` (enabled for any logged-in user once Item #6 lands).

### 6.2 Admin Management UI (`/manage`)
- **`ManagePage.jsx`**: Tabbed shell at `/manage` (hidden from main nav; ready to host Allowed Users, Bulk Tag Mgmt, JSON Exports, and dev-only DebugTools in later items).
- **`ArrangerManager.jsx`**:
  - Keyboard selector / create / edit / delete.
  - **Bulk JSON Import panel:** Upload `.json` file (or paste JSON) → triggers `/import/preview` → displays create/update counts, non-blocking warnings, and blocking errors → **Confirm Import** button.
  - **Export JSON** button for the selected keyboard.
  - **Manual Styles & Voices management:** Searchable list with Add / Edit modal (including inline OTS `slot`/`part`/`voiceName` rows on styles) and Delete.

### 6.3 Dev-Only Local-File Seeding (`local` Profile Only — Hidden in Production)
- Store a local editable seed file at `songlistcreator-appengine/src/main/resources/dev-seed/arranger-catalog-seed.json` (using the exact `ArrangerCatalogPayload` JSON schema — or an array of keyboard payloads) so realistic keyboard/style/voice entries can be dropped in for local testing.
- Expose a `@Profile("local")`-only endpoint (`POST /api/admin/dev/seed-arrangers`) that reads the local seed file and runs it directly through `ArrangerCatalogImporter.commit(...)`.
- Add a **"Seed Sample Arranger Catalog"** button inside `/manage` → **Debug / Test Tools** (strictly hidden in production builds / non-local profiles).

---

## 7. Confirmed Part 1 Decisions

1. **Standalone Domain:** `com.songlistcreator.core.domain.arranger` stays 100% standalone with zero knowledge of songs (`SongArrangerConfig` lives as a separate aggregate in `domain.song` in Part 3).
2. **Auth Sequencing:** Part 1 can be implemented ahead of Item #6; `/manage` and `/api/admin/keyboards/**` are pre-separated so Item #6 locks them down with zero refactoring.
3. **Main Nav:** **Arrangers** (`/arrangers`) is linked in the main top nav bar alongside `Songs` and `Set Lists`.
4. **Upsert Natural Key:** Matches by `slotNumber` when present (allowing name typo fixes in place), falling back to case-insensitive `(bankCategory, name)` on tab-only boards (`slotNumber == null`).
5. **Split / Partial Imports:** `voices` and `styles` are both optional in the upload JSON — omitted collections are left untouched on re-import.
6. **Favorites:** Any logged-in user can star/un-star Styles and Voices directly from `/arrangers` via `PUT /api/keyboards/{id}/styles/{styleId}/favorite` and `PUT /api/keyboards/{id}/voices/{voiceId}/favorite`.
7. **Dev-Only Seeding:** Seed sample arranger catalog from a local JSON file (`dev-seed/arranger-catalog-seed.json`), strictly `@Profile("local")` and hidden in production.
