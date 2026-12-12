# Grooming: Export Data to JSON (Songs & Set Lists)

> **Roadmap Item:** #7 in [Roadmap.md](../Roadmap.md)  
> **Status:** Groomed (Ready for Implementation)

---

## 1. Problem & Goal

Provide a simple, reliable way for admins to download full JSON backups of the application's core data directly from the hidden Manage screen (`/manage`).

Songs and Set Lists are exported as **separate JSON files** (two distinct export actions/endpoints) so each backup cleanly reflects its underlying entity table without duplicating song lyrics inside set list backups.

---

## 2. Permissions & UI Placement

- **Access:** **Admin-only** (enforced server-side under `/api/admin/export/**`, aligned with [auth-and-admin.md](auth-and-admin.md)).
- **UI Location:** Inside a **"Backups / Export"** tab on the hidden **`/manage`** screen — not exposed on the main Songs or Set Lists pages.
- **Scope:** Full-table backups only (all songs / all persisted set lists); no single-song or single-setlist export required.

---

## 3. Endpoints & File Format

Both endpoints return **pretty-printed JSON** (2-space indented) with HTTP download headers:
- `Content-Type: application/json; charset=utf-8`
- `Content-Disposition: attachment; filename="<type>-export-YYYY-MM-DD.json"`

### 3.1 Export Songs (`GET /api/admin/export/songs`)
- **Filename:** `songs-export-YYYY-MM-DD.json`
- **Payload:** Metadata wrapper containing all `Song` records in the shared library with all active entity fields (`id`, `userId`, `title`, `artist`, `lyrics`, `genre`, `key`, `timeSignature`, `tempo`, `rhythm`, `referenceUrl`, `tags`, `created`, `modified`, `createdBy`, `modifiedBy`, etc.):

```json
{
  "exportedAt": "2026-12-12T23:35:00Z",
  "version": 1,
  "type": "songs",
  "count": 142,
  "songs": [
    {
      "id": 5629499534213120,
      "userId": "default-user",
      "title": "Amazing Grace",
      "artist": "John Newton",
      "key": "G",
      "timeSignature": "3/4",
      "tempo": "72 BPM",
      "tags": ["Hymn", "Classic"],
      "lyrics": "[G]Amazing grace how [C]sweet the [G]sound...",
      "created": "2026-01-15T10:00:00Z",
      "modified": "2026-12-10T18:30:00Z"
    }
  ]
}
```

### 3.2 Export Set Lists (`GET /api/admin/export/setlists`)
- **Filename:** `setlists-export-YYYY-MM-DD.json`
- **Payload:** Metadata wrapper containing **only the persisted `SetList` entity data** — **no embedded song lyrics or song objects** (`id`, `userId`, `name`, `songs: [{ songId, transposition }]`, plus any future fields such as `keyboardId`, `arrangerConfigId`, `createdBy`, `modifiedBy`):

```json
{
  "exportedAt": "2026-12-12T23:35:00Z",
  "version": 1,
  "type": "setlists",
  "count": 18,
  "setLists": [
    {
      "id": 5634161670881280,
      "userId": "default-user",
      "name": "Sunday Morning",
      "songs": [
        { "songId": 5629499534213120, "transposition": 2 },
        { "songId": 5639445604728832, "transposition": 0 }
      ]
    }
  ]
}
```

---

## 4. UI Details (`/manage` → Backups / Export Tab)

- Two clear download cards/buttons:
  1. **Export All Songs (JSON)** — triggers download of `songs-export-YYYY-MM-DD.json` (shows loading state + basic error feedback if the request fails).
  2. **Export All Set Lists (JSON)** — triggers download of `setlists-export-YYYY-MM-DD.json` (with helper text noting it exports set list structure/references only, not embedded song contents).
- *(Future extensibility)* When Item #5 (Arranger Configs) is implemented, additional backup buttons (e.g., Keyboard Catalogs / Song Arranger Configs) can live cleanly in the same Backups / Export tab.
