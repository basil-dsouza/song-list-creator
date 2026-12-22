# SongList Creator — Roadmap

This document tracks planned features, enhancements, and cleanup items for SongList Creator.

---

## Status Legend

- **Completed** — Deployed and verified in production.
- **Dev Complete** — Implemented and verified locally; awaiting user acceptance/deployment verification.
- **Groomed** — Detailed requirements and data model finalized; ready for implementation.
- **Planned** — Groomed at a high level and ready to prioritize.
- **Needs Detailed Grooming** — Requires a dedicated design/requirements session before implementation.
- **Low Priority** — Backlog / cleanup items to revisit later.

---

## Roadmap Items

### 1. URL-Only (Unpersisted) Set Lists
- **Status:** Completed
- **Summary:** Create and share set lists purely via URL parameters without persisting them to Datastore.
- **Notes:**
  - Core implementation is complete in `SetListEditor` and `SetListViewer` (`/setlists/view?name=...&songs=id:trans,...`), deployed and verified.

---

### 2. "Lyrics Only" Mode (Toggle Chords & Arranger Visibility On the Fly)
- **Status:** Dev Complete — see [roadmap/toggle-chords.md](roadmap/toggle-chords.md)
- **Summary:** Allow viewers of a set list (saved or URL-only) to toggle **`Lyrics Only`** mode on or off for the entire set list.
- **Details:**
  - **`Lyrics Only`** toggle lives in the `SetListViewer` sticky header (not required on `SongViewer`) and applies to the entire set list with no per-song overrides.
  - Defaults to OFF (chords visible) on every open — purely in-memory UI state (no `localStorage`, URL params, or backend persistence).
  - When enabled: strips `[...]` chord tokens, collapses chord-only lines while keeping stanza blank lines/headers, cleans leftover whitespace, switches to tighter line spacing (consolidated into a shared `LyricsDisplay` component), and hides arranger config details (once Item #5 Part 3 lands).
  - *(Optional, implementing agent's judgment)* Hide `Key:` / `Transposed` badges on song cards while in `Lyrics Only` mode.

---

### 3. Song Attribute: Enhanced Tag Management
- **Status:** Dev Complete — see [roadmap/enhanced-tag-management.md](roadmap/enhanced-tag-management.md)
- **Summary:** Upgrade song tagging with autocomplete chips, add multi-tag filtering to song search, and provide a Tag Management screen for bulk rename/merge/delete.
- **Details:**
  - Replace `SongEditor`'s comma-separated tags input with an autocomplete tag-chip input backed by `GET /api/songs/tags`, preserving the user's original casing for new tags and snapping case-insensitive matches to existing canonical tags.
  - Add a compact **Tag Filter dropdown** next to the search bar in `SongSelectionList` (shared by Song List & Set List Editor) using **ALL selected tags (`AND`)** matching, clearly labeled in the UI.
  - Add a **Tag Management** screen (Admin screen) listing all tags with song counts and supporting bulk rename, merge, and delete across all songs.

---

### 4. Song Attribute: Tempo & Time Signature
- **Status:** Dev Complete — see [roadmap/tempo-and-time-signature.md](roadmap/tempo-and-time-signature.md)
- **Summary:** Support tracking song tempo and surfacing time signature cleanly across editing and viewing flows.
- **Details:**
  - Add optional free-text `tempo` to `Song` / `SongRecord`, `SongEditor`, `SongViewer`, and `SetListViewer` (displayed literally as entered, hidden when empty).
  - Add optional `timeSignature` to `SongEditor` (free text with preset suggestions: `1/2`, `2/4`, `3/4`, `6/8`, `4/4`) and `SongViewer` (hidden when empty; already displayed in `SetListViewer`).
  - Keep `SongSelectionList` uncluttered (do not add tempo/time signature badges there), preserve untouched fields on song update, and exclude `rhythm` (see Item #8).

---

### 5. Song Attribute: Arranger Configs (Styles, Voices & Devices)
- **Status:** Dev Complete — see [roadmap/arranger-configs.md](roadmap/arranger-configs.md)
- **Summary:** Maintain a catalog of arranger keyboards (Styles with embedded OTS, and Voices) via bulk JSON upload, provide rich Style/Voice search, and attach one or more keyboard-specific configs to each song (with Set List & URL-only Set List support).
- **Details:**
  - **Catalog (Admin-managed, public read-only):** `Keyboard`, `KeyboardStyle` (with embedded `OtsEntry` supporting multi-voice `part` layers), and `Voice` entities in Cloud Datastore; primary ingestion via validated JSON bulk upload (with upsert & export) plus manual CRUD.
  - **Song Configs & Set Lists:** Multiple `SongArrangerConfig` entries per song (managed via a modal/drawer on `SongViewer` with embedded Style/Voice Finder); two-tier Set List selection (optional default Keyboard + optional per-song config override) supported in both persisted and URL-only set lists.

---

### 6. Authentication, Edit Restrictions & Admin Screen
- **Status:** Dev Complete — see [roadmap/auth-and-admin.md](roadmap/auth-and-admin.md)
- **Summary:** Add Google Sign-In (stateless signed `HttpOnly` cookie), restrict write operations to allowlisted editors on the shared library, and introduce a hidden Manage screen (`/manage`).
- **Details:**
  - **Auth & Nav:** Google Identity Services button → backend verifies Google ID token → issues signed `HttpOnly` JWT cookie (App Engine F1 scale-to-zero friendly), plus a `local`-profile-only dev role switcher. Replaces `"Default User / Free Tier"` with the logged-in user or **Guest Mode**.
  - **4-Tier Access Control & Audit:** Public (Guest) & unapproved signed-in users stay read-only (and can still create/view URL-only set lists); Datastore-allowlisted editors can create/edit/delete shared songs, persisted set lists, and song arranger configs (`userId` remains `"default-user"`, with `createdBy`/`modifiedBy` audit fields recording editor emails); Spring-property Admins (`app.auth.admin-emails`) get full editor + `/manage` access.
  - **Hidden Manage Screen (`/manage`):** Not linked from the main screen; manages the editor allowlist (`allowed_users`), houses dev-only `DebugTools` (seed sample songs hidden in prod, removed from main nav) and `/api/migration/**`, plus Admin tabs for Keyboard Catalog bulk upload (Item #5), Bulk Tag Management (Item #3), and JSON Exports (Item #7).

---

### 7. Export Data to JSON (Songs & Set Lists)
- **Status:** Groomed — see [roadmap/json-exports.md](roadmap/json-exports.md)
- **Summary:** Allow admins to download separate full-table JSON backups for Songs and persisted Set Lists from the `/manage` screen.
- **Details:**
  - **Admin-only (`/manage` → Backups / Export tab):** Protected under `/api/admin/export/**`; not exposed on public screens.
  - **Format:** Pretty-printed, date-stamped `.json` downloads wrapped with backup metadata (`exportedAt`, `version`, `type`, `count`).
  - **Songs Export (`GET /api/admin/export/songs`):** Full backup of all `Song` entities and their attributes.
  - **Set Lists Export (`GET /api/admin/export/setlists`):** Full backup of persisted `SetList` entities only (`id`, `name`, `songs: [{ songId, transposition, ... }]`) — **no embedded song contents**.

---

### 9. AI-Assisted Song Metadata, Tag Cleanup & Arranger Config Suggestions
- **Status:** Part 1: Dev Complete | Part 2: Groomed — see [roadmap/ai-suggestions.md](roadmap/ai-suggestions.md)
- **Summary:** Admin-only AI assistant inside `/manage` (plus an Admin-only shortcut on `SongViewer`) to suggest song metadata, clean up tags, and recommend keyboard arranger configs — rolled out in two phases sharing one JSON schema and Review/Apply UI.
- **Part 1 — Prompt Builder & JSON Paste/Apply (Status: Dev Complete, \$0 API Cost):**
  - Strictly `ROLE_ADMIN` (`/api/admin/ai/**`, `/manage` → AI Assistant tab + Admin shortcut on `SongViewer`), supporting both single-song and filtered batch selection.
  - **Song Metadata mode:** User selects which fields to suggest (`artist`, `genre`, `key`, `timeSignature`, `tempo`, `tags`), with an **"Only fill if empty"** option enforced in both prompt and apply.
  - **Tag Cleanup & Suggestions mode:** Supports both **library-wide taxonomy cleanup** (merge/rename/delete) and **per-song tag audit/suggestions** (add/remove against canonical tags).
  - **Arranger Config Selection mode:** Compacts a selected keyboard's Styles & Voices (with optional filters like Favorites / time signature / full compact list), suggests matching Style/OTS/Voices/Tempo/Notes, and strictly validates catalog IDs on apply.
  - Generates a copyable prompt, accepts pasted/uploaded JSON, and renders an interactive diff preview with per-item checkboxes before saving.
- **Part 2 — Admin-Only Gemini API Integration, Model Tiers & Cost Audit (Status: Groomed):**
  - Adds 1-click **"Run with Gemini"** to all Part 1 modes via a lightweight Spring `RestClient` call to the Gemini REST API (`GEMINI_API_KEY`, graceful fallback when unset), feeding responses directly into the same Preview/Apply UI.
  - **Configurable Model Tiers:** `Fast / Budget`, `Balanced`, and `Best Quality` tiers (model IDs + per-1M token USD rates) configured in `application.properties` and overridable via environment variables.
  - **Token, Cost & Audit Logging:** Displays exact input/output/thought tokens and estimated USD cost after each run, persists every invocation to Datastore (`ai_usage_audit`), and surfaces monthly/all-time totals and run history in `/manage`.

---

### 10. Song Zoom-Out & Smart Chord-Over-Lyric Wrapping
- **Status:** Completed — see [roadmap/chord-wrapping-and-zoom.md](roadmap/chord-wrapping-and-zoom.md)
- **Summary:** Fix chord/lyric wrapping so chords always stay locked directly above their words/syllables, and add lightweight `A−` / `A+` font-size zoom controls (`60%`–`150%`, `10%` steps).
- **Details:**
  - **Stacked Chord-Over-Lyric Wrapping (`LyricsDisplay`):** Replace `relative -top-3` decoupled flex items with unbreakable `inline-flex flex-col` stacked chord/lyric units (handling mid-word chords, chord-only lines, and wide chords like `[Cmaj7]`).
  - **Zoom Controls (`SongViewer` & `SetListViewer`):** Compact `A−` / `%` (click to reset) / `A+` controls (`60%`–`150%` in `10%` steps), placed next to Transpose in `SongViewer` and globally in `SetListViewer`'s sticky header.
  - **In-memory only:** Resets to `100%` on every page load (no `localStorage`, URL params, or backend persistence). Frontend-only change.

---

## Low Priority / Backlog

### 8. Remove `rhythm` Attribute from the System
- **Status:** Low Priority
- **Summary:** Evaluate and remove the legacy `rhythm` field entirely from the domain model (`Song`), Datastore record (`SongRecord`), and UI (`SetListViewer`) once confirmed it is no longer needed.
