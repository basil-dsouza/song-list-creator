# Enhancing Song Selection and Search

## Overview
Improved the user experience for managing songs and set lists by adding search functionality to the Set List Editor and a direct "Add to Set List" action from the Song Viewer.

### Transposition Verification
- Confirmed `SetListEntry` and `SetListRecord` persistence logic via Unit Tests.
- **Fixed Persistence Issue:** The backend server was holding onto stale logic. Killing all Java processes and restarting the server resolved the issue where transposition wasn't saving.
- Verified Frontend UI for selecting songs and adjusting transposition.
- Confirmed end-to-end persistence (Create -> Save -> View -> Edit -> Verify Transposition Retained).
- **Note:** If you are running the backend in a separate terminal, please restart it to ensure schema changes are applied.

## Logging and Debugging
- **Backend Logging:** Added SLF4J `@Slf4j` annotations to `SongService` and `SetListService`.
    - Logs creation, updates, and deletions of Songs and SetLists.
    - Logs adding and removing songs from SetLists.
- **Frontend Logging:** Added `console.log` statements to track user actions:
    - Creating/Updating/Deleting Songs.
    - Creating/Updating/Deleting SetLists.
    - Adding Songs to SetLists via Modal.
    - Errors are logged with `console.error`.

## Deployment & Configuration
- **Configurations Created**:
    - `app.yaml`: GAE configuration.
    - `application-local.properties`: For local emulator.
    - `application-remote.properties`: For remote Datastore connection.
- **Frontend Integration**:
    - Updated `vite.config.js` to output build artifacts to `songlistcreator-appengine/src/main/resources/static`.
    - Added `SpaFallbackController` to support React routing in Spring Boot.
- **CI/CD**:
    - Created GitHub Actions workflow `.github/workflows/deploy.yaml`.
- **Runtime Modes Verified**:
    - `local`: Validated against Datastore Emulator.
    - `remote`: Validated against real Datastore.
    - `prod`: Validated build artifacts.

## Features Added

### 1. Song Search in Set List Editor
- **Component**: `SongSelectionList.jsx`
- **Functionality**: Replaced the simple list in `SetListEditor` with a reusable component that includes a search bar. Users can now filter songs by title or tags when building a set list.
- **Verification**: Verified searching for "Shape" filters the list correctly.
![SetList Search Verification](C:/Users/basil/.gemini/antigravity/brain/f4a63055-6055-4e9b-90dc-4b11d6152f96/verify_setlist_search_1766178105585.webp)

### 2. Add to Set List from Song Viewer
- **Component**: `AddToSetListModal.jsx`
- **Functionality**: Added a new "+ Add to Set List" button in `SongViewer`. Clicking it opens a modal to select a destination set list.
- **Verification**: Verified adding "Shape of You" to a new "Favorites" set list.
![Add to SetList Verification](C:/Users/basil/.gemini/antigravity/brain/f4a63055-6055-4e9b-90dc-4b11d6152f96/verify_add_to_setlist_retry_1766178174053.webp)

### 3. Set List Transposition
- **Component**: `SetListEditor.jsx`, `SetListViewer.jsx`
- **Functionality**: Users can now set a transposition (+/- semitones) for each song in a set list. The viewer displays the transposed key and lyrics.
- **Verification**: Verified editing transposition in `SetListEditor`. Confirmed values persist after save.
![Transposition Verification](C:/Users/basil/.gemini/antigravity/brain/f4a63055-6055-4e9b-90dc-4b11d6152f96/verify_transposition_persistence_1766179941104.webp)

## Components Created/Refactored
- `SongSelectionList.jsx`: New reusable component.
- `AddToSetListModal.jsx`: New modal component.
- `SongList.jsx`: Refactored to use `SongSelectionList`.
- `SetListEditor.jsx`: Refactored to use `SongSelectionList`.
- `SongViewer.jsx`: Updated to include "Add to Set List" button.
