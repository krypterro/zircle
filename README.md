# Zircle

<img src=".github/images/repository-icon.png" alt="Zircle" width="120" align="left">

**Zircle** is an improved, **entirely open-source** code editor and file manager for Android — a fork of [Squircle CE](https://github.com/massivemadness/Squircle-CE) with **code folding**, **project tabs**, and **improved SFTP** remote-project management.

Over 30 programming languages, syntax highlighting, code completion, Git integration, selectable editor themes, unlimited undo/redo, and SFTP/FTP(S) file access — on top of the solid Squircle CE foundation.

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE) [![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-brightgreen.svg)](#building-from-source) [![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF.svg)](https://kotlinlang.org)

## What Zircle adds over Squircle CE

### Code folding

- Fold-aware editor layout, rendering, and touch handling in the forked `sora-editor` engine, with gutter fold arrows and a `CodeFoldManager`.
- **Edit → Fold All / Unfold All**.
- Keyboard shortcuts **Ctrl+Shift+[** (fold all) and **Ctrl+Shift+]** (unfold all).
- Toggle under **Settings → Editor → Code Folding**.
- Works in line-break mode; Word Wrap auto-unfolds.
- Unit-tested (`CodeFoldManagerTest` in the editor submodule).

### Project tabs and remote projects

- **Named remote projects** are first-class objects, grouped under their saved server — multiple project roots per SFTP/FTP server, instead of one workspace per server.
- A full-screen **Servers & Projects** manager: add/edit/delete servers and projects with explicit **Open / Edit / Delete** actions and expandable server cards.
- A **quick project switcher** in the editor drawer: *Files on this device*, *Remote projects*, server rows, their projects, and a *Manage servers & projects* shortcut.
- A **Projects** button in the editor toolbar so you can jump back to project management without leaving your work.
- Open files and projects in **tabs**, and switch projects on demand instead of a persistent side rail that eats editor width.

### Improved SFTP

- Remote project connection flow reworked: project UUID and server filesystem UUID are kept distinct, so several projects can share one saved server and its credentials.
- Fixed a bug where Android local-storage permission was required before *any* workspace could open — which blocked SFTP connections on fresh installs. The permission check now applies to the local filesystem only.
- **Test Connection** in the Add Server flow.
- Credentials stay server-scoped (never duplicated into project records); imported private keys are stored in the app's internal storage.
- SFTP, FTP and FTPS backends retained from Squircle CE.

### Other Zircle changes

- **Code formatter** (Tools → Format) with indentation-aware formatting for JSON, HTML, Python, and PHP.
- Improved PHP/HTML grammar handling (embedded language scopes) and language configuration updates.
- **Zircle branding**: new launcher icon, splash screen, petroleum/teal UI palette, and the `com.zino.zircle` application identity.

## How it compares to Squircle CE

| Area | Squircle CE | Zircle |
|------|-------------|--------|
| Code folding | — | Gutter fold arrows, Fold All / Unfold All, shortcuts, folding setting |
| Remote projects | One workspace per saved server | Named remote projects, many per server |
| Project management | Workspace rail / drawer list | Full-screen Servers & Projects manager + quick switcher |
| SFTP setup | Manual server entry | Test Connection, server-scoped credentials, fresh-install permission fix |
| Formatting | — | Format tool for JSON, HTML, Python, PHP |
| Identity | `com.blacksquircle.ui` | `com.zino.zircle` (overridable at build time) |
| Branding | Squircle CE | Zircle icons, splash, palette |

## Open source

Zircle is **entirely open source**:

- Application code: **Apache License 2.0** (see [LICENSE](LICENSE) and [NOTICE](NOTICE)); upstream Squircle CE copyright notices are retained.
- Editor engine: the `sora-editor` submodule is Zircle's fork of [Rosemoe/sora-editor](https://github.com/Rosemoe/sora-editor), licensed **LGPL-2.1**.
- The **foss** build flavor contains **no closed-source libraries** — it is the variant ZinoMX builds and releases. The optional `gms` flavor adds Google Play dependencies for users who want them.

## Screenshots

<img src=".github/images/repository-screenshots.png" alt="Zircle screenshots">

## Building from source

### Requirements

- **Android SDK** with platform/build-tools (compileSdk 36); JDK **17**
- **Gradle 8.13** wrapper (included)
- At least **4 GB RAM**
- **Linux** or **macOS** (Windows via [Git Bash](https://gitforwindows.org/))
- Roughly **1.1 GB** free disk space for a full multi-variant build

### Clone

```bash
git clone --recursive https://github.com/krypterro/zircle.git zircle
cd zircle
# if you forgot --recursive:
git submodule update --init --recursive --depth=1
```

### Configure

Create `local.properties` in the repository root (never commit it):

```properties
sdk.dir=/absolute/path/to/android-sdk

# Optional: signing config for release builds
KEYSTORE_PATH=/absolute/path/to/keystore.jks
KEYSTORE_PASSWORD=...
KEY_ALIAS=...
KEY_PASSWORD=...
```

### Build

```bash
./gradlew assembleFossRelease
```

Useful overrides (available in this fork):

```bash
# Sideload-friendly target SDK (default is 36)
./gradlew :app:assembleFossRelease -PtargetSdk=35

# Custom application ID (default: com.zino.zircle)
./gradlew :app:assembleFossRelease -PappId=com.example.zircle
```

Output: `app/build/outputs/apk/foss/release/app-foss-release.apk`

Or open the project in [Android Studio](https://developer.android.com/studio/) and run the `foss` configuration.

### Flavors

| Flavor | Contents |
|--------|----------|
| `foss` | No closed-source libraries. ZinoMX builds and releases this variant. |
| `gms` | Includes Google Play dependencies. |

### Tests

```bash
./gradlew testDebugUnitTest
# editor-engine folding tests live in the submodule:
./gradlew :sora-editor:editor:testDebugUnitTest --tests "*CodeFoldManagerTest"
```

Host-specific build, re-signing, APK delivery, and Waydroid test notes: [docs/local-build-notes.md](docs/local-build-notes.md).

## Project structure

```text
app/                  Application entry point, flavors, manifest
build-logic/          Convention plugins (SDK versions, module setup)
core-common/          Shared utilities and extensions
core-navigation/      Navigation routes and implementation
core-redux/           State management
core-ui/              Design system, theme, icons, splash
feature-editor/       Editor screen, formatter, code editor integration
feature-explorer/     File tree, workspaces, remote projects manager
feature-servers/      Saved server connections (SFTP/FTP/FTPS)
feature-settings/     App and editor settings
feature-extras/       Git, fonts, themes, shortcuts, terminal
filesystems/          Local, SFTP, FTP filesystem backends
sora-editor/          Editor engine submodule (fork with code folding)
```

## Contributing

Issues and pull requests are welcome. Please keep changes focused, include unit tests where practical, and follow the existing module structure and Kotlin style.

## Credits and license

- **Zircle** © 2026 ZinoMX — a modified derivative of Squircle CE.
- **Squircle CE** © Squircle CE contributors, licensed under Apache-2.0.
- **sora-editor** © Rosemoe and contributors, licensed under LGPL-2.1.

See [LICENSE](LICENSE), [NOTICE](NOTICE), and [PRIVACY-POLICY.md](PRIVACY-POLICY.md).
