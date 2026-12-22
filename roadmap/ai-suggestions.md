# Grooming: AI-Assisted Song Metadata, Tag Cleanup & Arranger Config Suggestions

> **Roadmap Item:** #9 in [Roadmap.md](../Roadmap.md) (split into **Part 1** and **Part 2**)  
> **Status:** Part 1: Dev Complete | Part 2: Groomed

---

## 1. Problem & Goal

Maintaining rich, consistent metadata across a growing song library—`artist`, `genre`, `key`, `timeSignature`, `tempo`, clean `tags`, and keyboard-specific `SongArrangerConfig` assignments—is time-consuming to do manually.

At the same time, exposing live AI calls broadly carries two risks:
1. **Billing exposure:** Only trusted admins should be able to trigger paid AI calls.
2. **Complexity:** Building AI generation, schema validation, and review/apply all at once creates unnecessary risk before prompt quality is proven.

This feature solves both by splitting into two clean, incremental phases sharing a **single JSON contract and admin Review/Apply UI**:
- **Part 1 (Zero API Cost):** Admin-only **Prompt Builder + JSON Paste/Upload + Diff Preview & Selective Apply** inside `/manage` (with an Admin-only shortcut from `SongViewer`).
- **Part 2 (1-Click In-App Gemini API):** Admin-only Gemini REST API execution hooked directly into the same modes and Preview/Apply UI, with **configurable model tiers** in Spring properties and **token/cost tracking + Datastore audit history**.

---

## 2. Access Control & Entry Points

- **Strictly Admin-Only (both Part 1 and Part 2):**
  - All backend endpoints live under `/api/admin/ai/**`, which is automatically restricted to `ROLE_ADMIN` by [SecurityConfig.java](../songlistcreator-appengine/src/main/java/com/songlistcreator/appengine/security/SecurityConfig.java#L70).
  - Never exposed to Guests, unapproved users, or regular Editors.
- **Primary Workspace:** New **AI Assistant** tab inside [ManagePage.jsx](../songlistcreator-ui/src/components/ManagePage.jsx) (`/manage?tab=ai`).
- **Admin Shortcut on `SongViewer`:** When `isAdmin` is true, display a subtle **`AI Suggest`** link/button on [SongViewer.jsx](../songlistcreator-ui/src/components/SongViewer.jsx) that navigates to `/manage?tab=ai&songId=<id>` with that song pre-selected.

---

## 3. Shared Modes & Song Selection (Part 1 & Part 2)

### 3.1 Song Selector (Single + Filtered Batch)
Used by **Song Metadata**, **Per-Song Tag Suggestions**, and **Arranger Config Selection**:
- **Single-song mode** (default when opened via `SongViewer` shortcut) or **multi-select batch mode**.
- **Quick Filters** to make backfilling fast:
  - Search by title/artist or filter by existing tag.
  - Quick filter chips: **Missing Tempo**, **Missing Time Sig**, **Missing Genre**, **Missing Tags**, **No Config for Selected Keyboard**.
- **Prompt Context Controls:**
  - Toggle for lyrics context: **Title/Artist/Chords Summary** *(default for batches, lower tokens)* vs. **Include Lyrics Snippet (first ~20 lines)** vs. **Full Lyrics**.
  - Soft batch-size guidance/cap (e.g., default recommended max `20` songs per prompt for metadata/tags, `10` songs per prompt for arranger configs) so responses stay accurate and avoid truncation.

---

### 3.2 Mode 1 — Song Metadata Suggestions
- **Field Checkboxes (user chooses which fields to suggest):**
  - `artist`
  - `genre`
  - `key`
  - `timeSignature` *(hinted with standard values: `4/4`, `3/4`, `6/8`, `2/4`, `1/2`)*
  - `tempo` *(e.g. `"120 BPM"` or numeric BPM matching library conventions)*
  - `tags` *(prefers existing canonical tags from the library)*
  - *(Excludes legacy `rhythm` per Roadmap Item #8.)*
- **"Only fill if empty" toggle:**
  - Available globally (default **ON**) with optional per-field override.
  - Passed into the prompt instructions **and** enforced again during preview/apply so existing user-entered values are never accidentally overwritten unless explicitly allowed.

---

### 3.3 Mode 2 — Tag Cleanup & Suggestions
Two focused sub-modes (selectable inside Mode 2):

1. **Library-Wide Tag Taxonomy Cleanup:**
   - Feeds the AI the complete list of existing tags with song counts (from `GET /api/songs/tags` / tag summary).
   - AI proposes structured taxonomy actions:
     - `rename` (`from` → `to`, reason) — e.g. normalize casing/spelling (`"praise & worship"` → `"Worship"`).
     - `merge` (`sources[]` → `target`, reason) — e.g. consolidate duplicates (`["Fast", "Upbeat", "High Energy"]` → `"Upbeat"`).
     - `delete` (`tag`, reason) — e.g. remove junk/one-off typos.
   - Apply step executes the approved operations using the same backend bulk tag-mutation logic as [TagAdminController.java](../songlistcreator-appengine/src/main/java/com/songlistcreator/appengine/controller/TagAdminController.java).

2. **Per-Song Tag Audit & Suggestions:**
   - Feeds selected songs + the canonical library tag list.
   - AI proposes per song:
     - `addTags`: tags to add (distinguishing **existing canonical tags** vs. **newly proposed tags** in the diff UI).
     - `removeTags`: redundant/incorrect tags currently on the song (optional — user can toggle **"Suggest removals"** ON/OFF).
   - Supports **"Only suggest for songs with no tags"** quick filter / guard.

---

### 3.4 Mode 3 — Arranger Config Selection
- **Target Keyboard:** Admin picks one keyboard from the Arranger Catalog (`GET /api/keyboards`).
- **"Only songs without a config for this keyboard"** filter/toggle (default **ON**).
- **Compact Catalog Context Controls** (keeps prompts small & accurate even with 500+ styles/voices):
  - **Style Pool:** `Favorites Only` | `Filter by Song Time Signature(s)` | `Filter by Genre/Bank Category` | `Full Compact Catalog`.
  - **Voice Pool:** `Use Style's Built-in OTS Only` | `Favorites Only` | `Filter by Voice Category` | `Full Compact Catalog`.
  - Compact 1-line catalog format in prompt:
    - Style: `id | name | genre/subGenre | timeSig | bpmMin-bpmMax (def defaultBpm) | feel | energyTags | OTS: 1:v1, 2:v2...`
    - Voice: `id | name | bankCategory | voiceType | tags`
- **Suggested Fields per Song:**
  - `label` (e.g., `"Main Groove"`, `"Soft Ballad"`)
  - `keyboardStyleId` + `styleName`
  - `otsSlot` (`1`–`4`, nullable)
  - `voices`: array of `{ part, voiceId, voiceName }` *(optional override/layered voices)*
  - `tempo` *(optional tempo override)*
  - `notes` *(short playing tip, e.g. variation/intro suggestion)*
  - `reason` *(shown in review UI only, not persisted)*
- **Strict Catalog Validation on Parse/Apply:**
  - Every `keyboardStyleId` must exist on the selected `keyboardId` (if ID is missing/wrong, attempt exact case-insensitive `styleName` match on that keyboard; otherwise flag as an error and block apply for that row).
  - Every `voiceId` is validated the same way against `voices` for that `keyboardId` (unmatched custom voice names are flagged clearly as warnings).
  - Option in preview: **Create new config** (default, sets `isDefault = true` only if the song has no existing default for that keyboard) or **Skip** if a config already exists.

---

## 4. Part 1 — Prompt Builder + JSON Paste/Upload + Review & Apply

> **Goal:** Full end-to-end AI suggestion workflow with **\$0 API cost**, zero API keys, and minimal backend complexity.

### 4.1 User Flow
1. Admin opens `/manage` → **AI Assistant** (or clicks **`AI Suggest`** on `SongViewer`).
2. Picks a **Mode** (`Song Metadata`, `Tag Cleanup`, or `Arranger Config`), selects target songs/options, and clicks **Generate Prompt**.
3. Prompt preview box displays:
   - The generated prompt (editable if desired) + approximate character/token count.
   - **Copy Prompt** button (one-click clipboard copy).
4. Admin pastes the prompt into their preferred external AI tool (Gemini web app, etc.) and copies the JSON response.
5. Admin pastes the JSON into the **Response JSON** box (or uploads a `.json` file) and clicks **Parse & Preview**.
6. **Review & Selective Apply UI** displays:
   - Validation summary (valid items, skipped-because-not-empty items, warnings/errors).
   - Per-song / per-action diff cards with **checkboxes** (checked by default for valid items; unchecked/disabled for invalid items):
     - Metadata: `Current Value` → `Suggested Value` (plus inline edit tweak if desired).
     - Tag Cleanup: affected song count + exact tag rename/merge/delete or `+tag` / `-tag` chips.
     - Arranger Config: resolved Style name/slot/category, OTS slot, Voices, Tempo, Notes, and AI reasoning.
7. Admin clicks **Apply Approved Changes** → backend persists only the checked changes and returns a summary (`updated`, `created`, `skipped`, `errors`).

### 4.2 Shared JSON Output Contracts (v1)

Every prompt instructs the model to return **strict JSON only** matching one of the three envelopes below:

#### Envelope A: Song Metadata (`mode: "METADATA"`)
```json
{
  "version": 1,
  "mode": "METADATA",
  "suggestions": [
    {
      "songId": 101,
      "fields": {
        "artist": "John Newton",
        "genre": "Hymn",
        "key": "G",
        "timeSignature": "3/4",
        "tempo": "82 BPM",
        "tags": ["Hymn", "Classic", "Grace"]
      },
      "reason": "Traditional 3/4 hymn typically played around 80-85 BPM."
    }
  ]
}
```
*(Fields not requested or intentionally left unchanged are omitted or `null`.)*

#### Envelope B: Tag Cleanup (`mode: "TAG_CLEANUP"`)
```json
{
  "version": 1,
  "mode": "TAG_CLEANUP",
  "taxonomyActions": [
    { "action": "merge", "sources": ["praise & worship", "Worship Song"], "target": "Worship", "reason": "Consolidate casing and phrasing" },
    { "action": "rename", "from": "christams", "to": "Christmas", "reason": "Fix typo" },
    { "action": "delete", "tag": "misc-test", "reason": "Unused test tag" }
  ],
  "songTagChanges": [
    {
      "songId": 101,
      "addTags": ["Hymn", "Slow"],
      "removeTags": ["misc-test"],
      "reason": "Align with canonical tags"
    }
  ]
}
```

#### Envelope C: Arranger Configs (`mode: "ARRANGER_CONFIG"`)
```json
{
  "version": 1,
  "mode": "ARRANGER_CONFIG",
  "keyboardId": 5629499534213120,
  "suggestions": [
    {
      "songId": 101,
      "label": "Slow 3/4 Hymn",
      "keyboardStyleId": 5630111222333444,
      "styleName": "6/8 Modern Ballad",
      "otsSlot": 1,
      "voices": [
        { "part": "R1", "voiceId": 5634161670881280, "voiceName": "Live! Grand Piano" }
      ],
      "tempo": "82 BPM",
      "notes": "Start with Main A, switch to Main C on final verse",
      "reason": "Matches 3/4 feel and slow tempo range"
    }
  ]
}
```

### 4.3 Part 1 Backend Endpoints (`/api/admin/ai/**`)
- `POST /api/admin/ai/prompt` — Shared backend prompt builder (single source of truth for Part 1 **Copy Prompt** and Part 2 **Run with Gemini**), returning the generated prompt plus catalog compaction metadata and approximate token estimate.
- `POST /api/admin/ai/apply/metadata` — Validates & applies approved per-song metadata updates (respecting `onlyIfEmpty` per field, preserving untouched fields, updating `modified` & `modifiedBy`).
- `POST /api/admin/ai/apply/tags` — Executes approved `taxonomyActions` (rename/merge/delete) and/or `songTagChanges` (`addTags`/`removeTags`, snapping case-insensitive matches to canonical tags).
- `POST /api/admin/ai/apply/arranger-configs` — Validates `keyboardId`, `keyboardStyleId`, and `voiceId`s against the Datastore catalog and creates approved `SongArrangerConfig` records.

---

## 5. Part 2 — In-App Gemini API Integration, Model Tiers & Cost Audit

> **Goal:** Add 1-click Gemini execution to every Part 1 mode with strict admin gating, configurable model tiers, visible token/cost breakdowns, and persistent Datastore audit logs.

### 5.1 Model Tier Configuration (`application.properties`, Env-Overridable)
Configure model tiers via `@ConfigurationProperties(prefix = "app.ai")` in `application.properties`:

```properties
# Gemini API Configuration (Part 2)
app.ai.gemini.api-key=${GEMINI_API_KEY:}
app.ai.gemini.base-url=${GEMINI_API_BASE_URL:https://generativelanguage.googleapis.com/v1beta}
app.ai.gemini.timeout-seconds=${GEMINI_API_TIMEOUT_SECONDS:60}
app.ai.default-tier=${APP_AI_DEFAULT_TIER:balanced}
app.ai.max-songs-per-run=${APP_AI_MAX_SONGS_PER_RUN:25}

# Configurable Model Tiers (model IDs + USD per 1M tokens)
app.ai.tiers.fast.label=Fast / Budget
app.ai.tiers.fast.model-id=${APP_AI_MODEL_FAST:gemini-2.5-flash-lite}
app.ai.tiers.fast.input-cost-per-million=${APP_AI_COST_FAST_IN:0.10}
app.ai.tiers.fast.output-cost-per-million=${APP_AI_COST_FAST_OUT:0.40}

app.ai.tiers.balanced.label=Balanced (Recommended)
app.ai.tiers.balanced.model-id=${APP_AI_MODEL_BALANCED:gemini-2.5-flash}
app.ai.tiers.balanced.input-cost-per-million=${APP_AI_COST_BALANCED_IN:0.30}
app.ai.tiers.balanced.output-cost-per-million=${APP_AI_COST_BALANCED_OUT:2.50}

app.ai.tiers.quality.label=Best Quality
app.ai.tiers.quality.model-id=${APP_AI_MODEL_QUALITY:gemini-2.5-pro}
app.ai.tiers.quality.input-cost-per-million=${APP_AI_COST_QUALITY_IN:1.25}
app.ai.tiers.quality.output-cost-per-million=${APP_AI_COST_QUALITY_OUT:10.00}
```

- **Why this works well:**
  - Updating to a newer Gemini model or adjusting pricing is a 1-line env var / properties change—no Datastore config UI overhead.
  - If `GEMINI_API_KEY` is blank, `GET /api/admin/ai/config` returns `apiEnabled: false` and the UI disables **Run with Gemini** with a helpful tooltip while keeping Part 1 (**Copy Prompt + Paste JSON**) fully usable.
  - Also supports `local` dev testing safely (optional mock/dry-run or real key via local env var).

### 5.2 Gemini REST Client (Lightweight, App Engine F1 Friendly)
- Use Spring's built-in `RestClient` to `POST {baseUrl}/models/{modelId}:generateContent` with `x-goog-api-key` header (never in URL query string so keys never leak into access logs).
- Request structured JSON output via `generationConfig.responseMimeType = "application/json"` (and optional `temperature: 0.2` for deterministic metadata/ID selection).
- Parse `candidates[0].content.parts[0].text` and `usageMetadata` (`promptTokenCount`, `candidatesTokenCount`, `thoughtsTokenCount`, `totalTokenCount`).
- Calculate `estimatedCostUsd`:
  ```text
  inputCost  = (inputTokens / 1_000_000.0) * tier.inputCostPerMillion
  outputCost = ((outputTokens + thoughtTokens) / 1_000_000.0) * tier.outputCostPerMillion
  estimatedCostUsd = inputCost + outputCost
  ```
- **Guardrails:**
  - `ROLE_ADMIN` required on all endpoints.
  - Hard request cap per run (default max `25` songs per API call, configurable via `app.ai.max-songs-per-run=25`) to prevent accidental huge prompts or timeouts on App Engine F1.
  - Strip markdown code fences if a model wraps JSON in ```` ```json ... ``` ```` before parsing.

### 5.3 Datastore Audit Entity: `ai_usage_audit` (`AiUsageAuditRecord`)
Every call to `POST /api/admin/ai/run` (both `SUCCESS` and `ERROR`) is persisted to Cloud Datastore for future reference and spend tracking:

| Field | Datastore Field | Indexed | Type | Notes |
| --- | --- | --- | --- | --- |
| `id` | `@Id` | Yes | `Long` | Auto-generated Datastore ID |
| `timestamp` | `timestamp` | Yes | `Date` | UTC execution timestamp (supports reverse-chronological queries) |
| `adminEmail` | `admin_email` | Yes | `String` | Authenticated admin's email from `CurrentUserHelper` |
| `mode` | `mode` | Yes | `String` | `METADATA`, `TAG_CLEANUP`, or `ARRANGER_CONFIG` |
| `modelTier` | `model_tier` | No (`@Unindexed`) | `String` | `fast`, `balanced`, `quality` |
| `modelId` | `model_id` | No (`@Unindexed`) | `String` | Exact Gemini model ID invoked |
| `songCount` | `song_count` | No (`@Unindexed`) | `Integer` | Number of songs included in the prompt |
| `songIds` | `song_ids` | No (`@Unindexed`) | `List<Long>` | Song IDs targeted (empty for library-wide taxonomy cleanup) |
| `inputTokens` | `input_tokens` | No (`@Unindexed`) | `Integer` | `promptTokenCount` |
| `outputTokens` | `output_tokens` | No (`@Unindexed`) | `Integer` | `candidatesTokenCount` |
| `thoughtTokens` | `thought_tokens` | No (`@Unindexed`) | `Integer` | `thoughtsTokenCount` (if reported by model, else `0`) |
| `totalTokens` | `total_tokens` | No (`@Unindexed`) | `Integer` | `totalTokenCount` |
| `estimatedCostUsd` | `estimated_cost_usd` | No (`@Unindexed`) | `Double` | Computed USD cost at configured tier rates |
| `durationMs` | `duration_ms` | No (`@Unindexed`) | `Long` | End-to-end API latency |
| `status` | `status` | Yes | `String` | `SUCCESS` or `ERROR` |
| `errorMessage` | `error_message` | No (`@Unindexed`) | `String` | Truncated error detail on failure (`null` on success) |

### 5.4 Part 2 Backend Endpoints (`/api/admin/ai/**`)
- `GET /api/admin/ai/config` — Returns `{ apiEnabled, defaultTier, maxSongsPerRun, tiers: [{ key, label, modelId, inputCostPerMillion, outputCostPerMillion }] }` (never exposes `GEMINI_API_KEY`).
- `POST /api/admin/ai/run` — Accepts `{ mode, tier, ...modeOptions }` (same options as `POST /api/admin/ai/prompt`), builds the prompt via the shared Part 1 service, invokes Gemini, records an `AiUsageAuditRecord`, and returns `{ responseJson, parsedResult, usage: { modelTier, modelId, inputTokens, outputTokens, thoughtTokens, totalTokens, estimatedCostUsd, durationMs, auditId } }`.
- `GET /api/admin/ai/audit?limit=50` — Returns recent audit entries plus aggregate totals (`totalRuns`, `totalTokens`, `totalCostUsd`, `monthTokens`, `monthCostUsd`).

### 5.5 Part 2 UI Additions (Inside `/manage` → AI Assistant)
- **Model Tier Selector** dropdown (showing label, model ID, and `$in / $out per 1M` hint) + **`Run with Gemini`** primary button right next to **`Copy Prompt`**.
- **Run Result Banner** right above the shared Preview & Apply UI showing:
  - Model used, duration, token breakdown (`input` / `output` / `total`), and estimated cost (e.g., `$0.0014`).
- **AI Usage & Cost Audit** sub-view/panel inside the AI Assistant tab:
  - Summary cards: **This Month Spend & Tokens**, **All-Time Spend & Tokens**, **Total Runs**.
  - History table: Timestamp, Admin, Mode, Model, Songs, Tokens (`in / out`), Est. Cost, Duration, Status.

---

## 6. Verification Checklist

### Part 1
- Non-admin users (Guest, Editor) receive `403 Forbidden` on `/api/admin/ai/**` and never see the `AI Suggest` button on `SongViewer` or `/manage`.
- Song Metadata mode respects field checkboxes and **"Only fill if empty"** both in generated prompt and on apply.
- Tag Cleanup mode supports both library-wide rename/merge/delete and per-song add/remove with diff preview and selective approval.
- Arranger Config mode compacts large catalogs cleanly, strictly validates `keyboardStyleId` and `voiceId` on apply, and creates valid `SongArrangerConfig` records.
- Unchecking any item in the Preview UI ensures it is not persisted on apply.

### Part 2
- `GET /api/admin/ai/config` never exposes `GEMINI_API_KEY`; when key is unset, Part 2 degrades gracefully while Part 1 remains functional.
- Selecting `fast` / `balanced` / `quality` invokes the configured Gemini model ID, returns structured JSON into the shared Preview & Apply UI, and displays exact token counts and USD cost.
- Both successful and failed API runs are logged to `ai_usage_audit` and appear in the **AI Usage & Cost Audit** panel with accurate monthly and all-time totals.
