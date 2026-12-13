# SongList Creator — Release Notes

> **App Engine Versioning Note:**  
> [songlistcreator-appengine/pom.xml](songlistcreator-appengine/pom.xml) configures `<version>GCLOUD_CONFIG</version>`, so `gcloud` auto-generates a timestamped App Engine version ID (`YYYYMMDDtHHMMSS` UTC) on every deployment (overriding `-Dapp.deploy.version=1` in [.github/workflows/deploy.yaml](.github/workflows/deploy.yaml)). All version IDs below are verified from `gcloud app versions list`.

---

## Release Summary (Roadmap Items #1 – #6)

| App Engine Version | Deployed (UTC) | Roadmap Item(s) | Feature Summary | Git Commit(s) | Status |
| --- | --- | --- | --- | --- | --- |
| *Pending deploy* | Unreleased | **#6** | Authentication, Edit Restrictions & Admin Screen (`/manage`) | Local workspace (not pushed) | Dev Complete |
| **`20261213t140741`** *(Serving 100%)* | `2026-12-13 14:08:07` | **#3**, **#4**, **#2** *(polish)* | Enhanced Tag Management & Multi-Tag Search, Tempo & Time Signature, Lyrics Only whitespace cleanup | `aade8ee` | Dev Complete |
| **`20261213t131152`** | `2026-12-13 13:12:29` | **#5** *(Part 3)*, **#2** | Song & Set List Arranger Linking, "Lyrics Only" Mode Toggle, CVP-305 & PSR-E583 Reference Data | `df88246`, `72c5a52` | Dev Complete |
| **`20261213t003426`** | `2026-12-13 00:34:51` | **#5** *(Part 1)* | Arranger Catalog Backend, Cucumber Tests, Style/Voice Finders & `/manage` Catalog UI | `72430d2` | Dev Complete |
| **`20261213t001646`** | `2026-12-13 00:17:34` | **#1**, **#5** *(Part 2)* | First production deploy of Stateless URL-Only Set Lists + Roadmap Docs + AI Catalog Import Prompt | `141924b` *(2026-08-28)*, `0341c0a`, `1824e92` | Completed (`#1`) / Ready (`#5 Pt.2`) |
| **`20260828t202220`** | `2026-08-28 20:23:08` | *(Pre-Item #1 UI fix)* | Mobile Horizontal Overflow Fix in Set List Editor & Song Selection | `01d2901` | Deployed |

---

## Unreleased (Local Workspace — Pending Deploy)

### Roadmap #6: Authentication, Edit Restrictions & Admin Screen (`/manage`)
- **App Engine Version:** Pending (will generate a new `YYYYMMDDtHHMMSS` version on push after GitHub Secrets & Google OAuth setup)
- **Status:** Dev Complete locally (`local` profile); awaiting GitHub Secrets configuration and push.
- **Highlights:**
  - **Google Sign-In + Stateless `HttpOnly` Session Cookie:**
    - Frontend integrates Google Identity Services (`GET /api/auth/me`, `POST /api/auth/google`, `POST /api/auth/logout`).
    - Backend verifies Google ID tokens against the configured Web OAuth Client ID and issues a signed HMAC-SHA256 `HttpOnly` cookie valid for 30 days (App Engine F1 scale-to-zero friendly).
  - **4-Tier Role-Based Access Control (`ANONYMOUS`, `VIEWER`, `EDITOR`, `ADMIN`):**
    - **Anonymous / Guest & Viewer:** Can browse songs, saved set lists, tags, and arranger catalogs, transpose songs, and build/edit/share **URL-only set lists**. Signed-in users can also favorite styles/voices in the Arranger Catalog.
    - **Allowlisted Editors (`allowed_users` in Datastore):** Can create, edit, and delete shared songs, persisted set lists, and song arranger configs while collaborating on the shared library.
    - **Admins (`app.auth.admin-emails`):** Full editor access plus access to `/manage`, `/api/admin/**`, and `/api/migration/**`. Revoking an editor takes effect immediately.
  - **Audit Fields:** Added `createdBy` (preserved after creation) and `modifiedBy` (updated on every edit) on both `Song` and `SetList`.
  - **Hidden `/manage` Screen & UI Gating:**
    - Replaced `"Default User / Free Tier"` in the navbar with **Guest Mode + Sign In** or the signed-in user's avatar, name, role badge, and **Sign Out**.
    - Added **Allowed Users** tab in `/manage`; moved `DebugTools` inside `/manage` (shown only in local dev mode) and removed the standalone `/debug` nav link.
    - Guarded `/new`, `/edit/:id`, `/setlists/:id/edit`, and `/manage` routes and hid write buttons for non-editors.
  - **Local Development Mode & CI Secrets:**
    - `local` profile defaults to `Local Admin` with a **DEV** role switcher (`Guest` / `Viewer` / `Editor` / `Admin`) so local testing works without Google OAuth.
    - Deployment workflow injects `GOOGLE_CLIENT_ID`, `APP_AUTH_JWT_SECRET`, and `APP_ADMIN_EMAILS` from GitHub Secrets at deploy time so no emails or secrets are stored in git.

---

## App Engine Version `20261213t140741` (Currently Serving 100%)
- **Deployed:** `2026-12-13 14:08:07 UTC`
- **Git Commit:** `aade8ee`

### Roadmap #3: Enhanced Tag Management & Multi-Tag Search
- **Autocomplete Tag Chips (`SongEditor`):** Replaced comma-separated tag text entry with `TagChipInput`, backed by `GET /api/songs/tags`, snapping case-insensitive matches to canonical library tags while preserving original casing for new tags.
- **Multi-Tag Filter (`SongSelectionList`):** Added a compact Tag Filter dropdown alongside song search using **ALL selected tags (`AND`)** matching across both Song List and Set List Editor.
- **Bulk Tag Management (`/manage` → Tag Management):** Added `TagManager` UI and admin endpoints (`PUT /api/admin/tags/rename`, `DELETE /api/admin/tags`) to list tag counts and rename/merge or delete tags across all songs.

### Roadmap #4: Tempo & Time Signature
- Added free-text `tempo` to `Song` / `SongRecord`, `SongEditor`, `SongViewer`, and `SetListViewer` (hidden when empty).
- Surfaced `timeSignature` in `SongEditor` with preset suggestions (`1/2`, `2/4`, `3/4`, `6/8`, `4/4`) and displayed it on `SongViewer` and `SetListViewer` (hidden when empty), keeping `SongSelectionList` uncluttered.
- Preserved untouched fields (`genre`, `referenceUrl`, `rhythm`) during song updates.

### Roadmap #2 Polish: "Lyrics Only" Whitespace Cleanup
- Updated `LyricsDisplay` to trim leading spaces left after stripping `[Chord]` tokens at the start of lyric lines in **Lyrics Only** mode.

---

## App Engine Version `20261213t131152`
- **Deployed:** `2026-12-13 13:12:29 UTC`
- **Git Commits:** `df88246`, `72c5a52`

### Roadmap #5 (Part 3): Song & Set List Arranger Linking + Reference Data
- Added `SongArrangerConfig` aggregate allowing multiple keyboard-specific configs (Style, OTS slot, layered R1/R2/Left voices, tempo, registration, notes) per song, plus modal management in `SongViewer` with device keyboard preference persisted in `localStorage`.
- Added two-tier arranger config selection in `SetListEditor` and hydrated display in `SetListViewer` (for both persisted and URL-only set lists, with `:none` / explicit config ID URL tokens).
- Added keyboard cascade-delete usage warning in `ArrangerManager` and dev seed `song-arranger-configs-seed.json`.
- Added Yamaha CVP-305 and PSR-E583 catalog reference files in `reference/` (`72c5a52`).

### Roadmap #2: "Lyrics Only" Mode Toggle
- Added an in-memory **Lyrics Only** toggle to `SetListViewer`'s sticky header (applying to the whole set list, defaulting to OFF on every load).
- Consolidated chord/lyric rendering into `LyricsDisplay` to strip `[...]` chord tokens, collapse chord-only lines, hide `Key:` / `Transposed` badges, and hide arranger config summaries for singers.

---

## App Engine Version `20261213t003426`
- **Deployed:** `2026-12-13 00:34:51 UTC`
- **Git Commit:** `72430d2`

### Roadmap #5 (Part 1): Arranger Catalogs, Style/Voice Finders & Manage UI
- Added `Keyboard`, `KeyboardStyle` (with embedded `OtsEntry` slots & multi-voice parts), and `Voice` entities in Cloud Datastore (`domain.arranger`).
- Built `/arrangers` catalog view with rich `StyleFinder` and `VoiceFinder` search/filters and favorites.
- Added `/manage` Arranger Catalog admin tab supporting JSON bulk upload/preview/upsert commit, JSON export, keyboard management, and local dev seeding (`dev-seed/arranger-catalog-seed.json`).

---

## App Engine Version `20261213t001646`
- **Deployed:** `2026-12-13 00:17:34 UTC`
- **Git Commits:** `141924b` *(committed `2026-08-28`, first pushed/deployed with this release)*, `0341c0a`, `1824e92`

### Roadmap #1: Stateless URL-Only Set Lists (`141924b` — Completed)
- Added support for building, viewing, editing, and sharing set lists purely via URL parameters (`/setlists/view?name=...&songs=id:trans,...`) without persisting to Cloud Datastore.
- Added **View / Share as URL** in `SetListEditor`, plus **URL-only (Unsaved)** badge, **Copy Link**, **Edit List**, and **Save to Account** in `SetListViewer`.

### Roadmap #5 (Part 2): AI Catalog Import Prompt & Grooming Docs (`0341c0a`, `1824e92`)
- Added reusable AI prompt at [prompts/arranger-catalog-import-prompt.md](prompts/arranger-catalog-import-prompt.md) for converting keyboard reference data lists into validated import JSON files.
- Added [Roadmap.md](Roadmap.md) and detailed feature specs in [roadmap/](roadmap/).

---

## App Engine Version `20260828t202220` *(Pre-Roadmap #1 UI Fix)*
- **Deployed:** `2026-08-28 20:23:08 UTC`
- **Git Commit:** `01d2901`
- Fixed horizontal mobile overflow in `SetListEditor` and `SongSelectionList` (deployed prior to pushing `141924b`).
