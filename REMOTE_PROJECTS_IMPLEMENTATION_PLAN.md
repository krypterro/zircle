# Remote SFTP Projects Implementation Plan

**Goal:** Replace one-server/one-workspace navigation with saved remote projects grouped by server, opened on demand from the editor drawer, while preserving current local workspaces and SFTP transport.

**Architecture:** Reuse the existing Room workspace table for remote project records (`WorkspaceType.SERVER`), where project UUID is distinct from `FileModel.filesystemUuid` (the saved server UUID). Replace automatic server workspace generation with a server/project catalog in the Explorer drawer. The selected project continues to drive the existing explorer tree.

**Tasks:**
1. Make `WorkspaceEntity` capable of storing remote project roots through repository methods and remove automatic server-as-workspace emission; preserve existing saved server `initialDir` as a fallback project until humans create named remote projects.
2. Add a remote server → project catalog UI to the editor drawer. Selecting a project calls the existing workspace-selection pipeline; add project CRUD and server selection without a permanent workspace rail.
3. Correct credential authentication to use a selected project’s `filesystemUuid` (server UUID), and clear selected remote projects when their server is changed/deleted.
4. Add unit tests for remote project mapping/selection/auth identity, run focused tests, build FOSS release, re-sign and verify APK.

**Verification gates:** remote projects on one server have unique workspace IDs but share the server filesystem ID; credential entry is keyed by server UUID; focused unit tests pass; release APK is signed, aligned, and has the required application ID.