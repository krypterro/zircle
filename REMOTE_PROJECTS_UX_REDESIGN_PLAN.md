# Remote Projects UX Redesign Implementation Plan

> **For Deckard:** implement task-by-task; preserve unrelated folding changes.

**Goal:** Make remote projects obvious and pleasant on a phone: a compact editor switcher for opening work, and a separate full-screen Servers & Projects screen for setup, editing, and deletion.

**Architecture:** Keep the existing `WorkspaceEntity(type=SERVER)` persistence. Add a full-screen `ProjectsRoute` in `feature-explorer`; it observes the existing Explorer state and renders server cards with explicit project rows/actions. Keep the editor drawer to a compact launch menu only. Add edit/upsert project support without duplicating SFTP credentials.

**Design rules (derived from VS Code’s workspace/remote separation and mobile IDE explorer conventions):**
- Editing and setup are separate from opening a project.
- A server is shown as one card with host/port metadata; projects are nested beneath it.
- Every important action has text plus an icon; never rely on long-press discovery.
- Project row actions are explicit: Open, Edit, Delete.

---

### Task 1: Navigation and project editing model
- Create `ProjectsRoute` and `EditRemoteProjectRoute` under `feature-explorer/api/.../navigation/`.
- Add repository `loadWorkspace(uuid)` and `upsertRemoteProject(uuid?, serverUuid, name, remotePath)`.
- Preserve project UUID on edit and require its `filesystemUuid` to remain the selected server UUID.
- Test creation/update mapping and the auth UUID invariant.

### Task 2: Full-screen Servers & Projects management screen
- Create `ui/projects/ProjectsScreen.kt` plus its route entry.
- Render a full-screen toolbar, introductory empty state, one clear primary action (`Add server`), and server cards that expose host/port, project count, explicit Edit Server and Add Project actions.
- Expand a server to project rows with folder icon, saved path, and explicit Open/Edit/Delete controls.

### Task 3: Compact editor drawer switcher
- Replace the current dense `Workspaces` catalogue with a two-level quick switcher: `Files on this device`, `Remote projects`, then server rows; within a server show projects plus one `Manage servers & projects` action.
- No long-press-only deletion, no configuration actions mixed into the normal open flow.

### Task 4: Verification
- Add/update focused Explorer tests, run Explorer + Servers unit suites, run full FOSS release build with Android 16-safe app id, re-sign v1/v2/v3, verify certificate/package/alignment/checksum.
