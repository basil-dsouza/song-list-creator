# Grooming: Authentication, Edit Restrictions & Admin Screen

> **Roadmap Item:** #6 in [Roadmap.md](../Roadmap.md)  
> **Status:** Groomed (Ready for Implementation)

---

## 1. Problem & Goal

Currently, all API endpoints and UI write actions are completely open (using a hardcoded `default-user` and displaying a placeholder `"Default User"` badge in the nav bar). Anyone visiting the site can create, edit, or delete songs and persisted set lists — or even hit `/api/migration/run-songs`.

The goals of this feature are to:
1. Restrict creating, editing, and deleting **songs**, **persisted set lists**, and **song arranger configs** to **logged-in, allowlisted users**, while keeping read-only browsing and **URL-only set lists** open to everyone.
2. Keep all authorized editors collaborating on the **same shared population** of songs and set lists (no per-user multi-tenancy for now).
3. Provide a **hidden Manage screen** (`/manage`), accessible strictly to admin emails configured via a Spring property, to manage the editor allowlist and host admin-only tools (Keyboard Catalog bulk upload, Bulk Tag Management, and dev-only Debug/Test tools).

---

## 2. Authentication Architecture

### 2.1 Chosen Approach: Google Identity Services + Signed `HttpOnly` Cookie
Designed specifically for **React SPA + Spring Boot + App Engine Standard F1 (`min_idle_instances: 0`)**:
- **Login Flow:**
  1. Frontend renders the **Sign In with Google** button (Google Identity Services).
  2. Frontend sends the returned Google ID token (`credential`) to `POST /api/auth/google`.
  3. Backend verifies the Google ID token's signature, issuer, expiry, and audience (`app.auth.google-client-id`) against Google's public keys, extracting the verified `email`, `name`, and `picture`.
  4. Backend issues a **signed `HttpOnly`, `SameSite=Lax` (`Secure` in prod) JWT cookie** (e.g., 14–30 day expiry, signed via HMAC-SHA256 using `app.auth.jwt-secret`).
- **Why a stateless signed cookie:**
  - Survives App Engine F1 scale-to-zero restarts without logging users out.
  - Adds zero Datastore session storage/reads.
  - Works seamlessly across Vite local dev (`localhost:5173` with `axios.defaults.withCredentials = true`) and App Engine production.
- **Immediate allowlist revocation:**
  - The cookie carries the verified identity (`email`, `name`, `picture`), while effective authorization (`ADMIN` / `EDITOR` / `VIEWER`) is evaluated on the backend against `app.auth.admin-emails` and Datastore `allowed_users` (with a short in-memory cache invalidated on allowlist changes). Removing someone from the allowlist revokes write access immediately rather than waiting for cookie expiry.

### 2.2 Auth Endpoints
- `POST /api/auth/google` — Verify Google ID token and set `HttpOnly` session cookie; return user profile & role.
- `GET /api/auth/me` — Return `{ authenticated, email, name, picture, role }` (`ANONYMOUS` | `VIEWER` | `EDITOR` | `ADMIN`).
- `POST /api/auth/logout` — Clear session cookie.

### 2.3 Configuration & Secrets
Spring properties (injected via environment variables / GitHub Actions Secrets during App Engine deploy — never committed to git):
- `app.auth.google-client-id=${GOOGLE_CLIENT_ID:}`
- `app.auth.jwt-secret=${APP_AUTH_JWT_SECRET:}`
- `app.auth.admin-emails=${APP_ADMIN_EMAILS:}` *(comma-separated admin emails, matched case-insensitively)*
- `app.auth.cookie-secure=${APP_AUTH_COOKIE_SECURE:true}` *(set `false` in `application-local.properties` for HTTP localhost)*
- `app.auth.dev-mode=false` *(set `true` **only** in `application-local.properties` for local dev mock login switcher — enforced at startup by `AuthConfigurationValidator`)*
- `app.cors.allowed-origins=${APP_CORS_ALLOWED_ORIGINS:}` *(empty in production = same-origin only; defaults to `http://localhost:5173,http://127.0.0.1:5173` in `local`/`remote` profiles)*

> **Startup Guard (`AuthConfigurationValidator`):** Fails fast on boot if `app.auth.dev-mode=true` outside the `local` profile, or if `app.auth.dev-mode=false` with a blank or `< 32`-byte `app.auth.jwt-secret`.

---

## 3. Roles & Permission Matrix

All authorized editors edit the **existing shared data population** (`userId = "default-user"`), so existing queries and ownership filters continue to work with zero data migration, while reserving `userId` for potential future per-user libraries.

- **Audit Fields:** Add `createdBy` (set on create, preserved on update) and `modifiedBy` (set on every create/update) storing the authenticated editor/admin's email on `Song` (`SongRecord`) and `SetList` (`SetListRecord`) — matching `Song`'s existing `created` / `modified` timestamps.

| Capability | Anonymous | Viewer *(Signed in, not allowlisted)* | Allowed Editor *(In Datastore allowlist)* | Admin *(In `app.auth.admin-emails`)* |
| --- | :---: | :---: | :---: | :---: |
| Browse/search/view Songs, Saved Set Lists, Tags, Arranger Catalogs | Yes | Yes | Yes | Yes |
| Transpose Songs (read-only) | Yes | Yes | Yes | Yes |
| Create / edit / view **URL-only Set Lists** | Yes | Yes | Yes | Yes |
| Create / edit / delete **Songs**, **Persisted Set Lists**, **Song Arranger Configs**, toggle global **Arranger Catalog Favorites** & Auto-Format Chords | No (`401`) | No (`403`) | **Yes** | **Yes** |
| Access `/manage` & `/api/admin/**` (Allowed Users, Migration, Keyboard Catalog, Bulk Tag Mgmt, dev-only Debug Tools) | No (`401`) | No (`403`) | No (`403`) | **Yes** |

---

## 4. Data Model (`allowed_users`)

Stored in Cloud Datastore (`allowed_users` kind):

| Field | Required | Type | Notes |
| --- | --- | --- | --- |
| `email` | Yes | `String` (PK / normalized lowercase) | Approved editor's Google email address |
| `note` | No | `String` | Optional label (e.g., `"Guitarist"`, `"Worship Lead"`) |
| `added_by` | No | `String` | Admin email who added this user |
| `added_at` | Yes | `Date` | Timestamp added |

*(Admin emails listed in `app.auth.admin-emails` automatically have Editor + Admin privileges and do not need to be duplicated in `allowed_users`.)*

---

## 5. Hidden Manage Screen (`/manage`)

- **Hidden from main UI:** No link or button to `/manage` anywhere in the main navigation bar or public screens — accessed via direct URL (`/manage`).
- **Route & API Guard:** Non-admin or unauthenticated visitors navigating to `/manage` are redirected to `/` (or shown a clean `"Not Found"` / `"Access Denied"` view). All `/api/admin/**` and `/api/migration/**` endpoints enforce `ADMIN` role server-side.
- **Sections / Tabs inside `/manage`:**
  1. **Allowed Users:** View current allowlist, add new email (+ optional note), remove email. Also displays read-only list of configured Admin emails (from Spring property) for clarity.
  2. **Debug / Test Tools *(Dev/Local Only — Hidden in Production)*:** Moves existing `DebugTools` (e.g., *"Seed 20 Sample Songs"*) into `/manage` and removes the standalone `/debug` nav link, while keeping seeding/test actions **hidden in production builds / non-local profiles** so live data can never be accidentally polluted.
  3. **Future Manage Tabs (already groomed in other items):**
     - **Keyboard Catalog & Bulk JSON Upload** ([arranger-configs.md](arranger-configs.md))
     - **Bulk Tag Management** ([enhanced-tag-management.md](enhanced-tag-management.md))
     - **Backups / JSON Exports** ([json-exports.md](json-exports.md))

---

## 6. Main Frontend UI Changes

- **Auth Context (`AuthContext`):** Calls `GET /api/auth/me` on app startup and exposes `{ user, role, isEditor, isAdmin, login, logout }` across all components.
- **Navigation Bar (`App.jsx`):**
  - Replace the hardcoded `"Default User / Free Tier"` badge with:
    - **Logged out:** **"Guest"** (Guest Mode) badge + clean **Sign In** button (opens Google Sign-In).
    - **Logged in:** User's Google avatar + name + **Sign Out** button (plus a subtle `"View Only"` badge if role is `VIEWER`).
  - Hide **`New Song`** button unless `isEditor || isAdmin`.
  - Remove standalone **`Debug`** link from the main nav.
- **Conditional Write Controls:**
  - `SongList`, `SongViewer`: Hide `Create New Song`, `Edit`, `Delete`, `+ Set List` (persisted) for non-editors.
  - `SetListEditor` (`/setlists/new`): Remain accessible to everyone so unauthenticated users can create **URL-only set lists** (`Open as URL`), while hiding/disabling **`Save Set List`** unless `isEditor || isAdmin`.
  - `SetListViewer`: Hide **`Save to Account`** (on URL-only set lists) and **`Edit List`** (on persisted set lists) unless `isEditor || isAdmin`; keep **`Edit List`** enabled on URL-only set lists since editing a URL set list is stateless.
- **Local Dev Switcher (`local` profile only):** When `GET /api/auth/me` indicates dev-mode is active, show a compact dev role switcher (`Anon` / `Viewer` / `Editor` / `Admin`) for fast local testing.
