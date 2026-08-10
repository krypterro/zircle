# Zircle App Palette Implementation Plan

> **For Hermes:** Use subagent-driven-development skill to implement this plan task-by-task.

**Goal:** Apply the supplied petroleum-blue/teal and amber visual direction to Zircle's application chrome while leaving selectable editor syntax themes unchanged.

**Architecture:** The shared Compose `Colors` defaults define app-shell tokens. `MainScreen` currently receives a `ColorScheme` sourced from the selected editor theme; `toComposeColors()` must retain only its light/dark mode signal and stop importing individual editor-theme colors into app chrome. Syntax theme loading remains untouched.

**Tech Stack:** Kotlin, Jetpack Compose Material, AndroidX, Gradle.

---

### Task 1: Define semantic Zircle shell palettes

**Objective:** Replace generic current light/dark colors with documented petroleum/teal surfaces, amber interaction color, and readable text/state tokens.

**Files:**
- Modify: `core-ui/src/main/kotlin/com/blacksquircle/ui/ds/Color.kt`

**Step 1:** Update light and dark default `Colors` token values only.

**Step 2:** Preserve the existing `Colors` API and `toMaterialColors()` mapping so all components continue consuming semantic roles.

**Step 3:** Do not edit `feature-themes/impl/src/main/assets/themes/` or editor syntax/color-scheme implementation.

### Task 2: Decouple app chrome from selected editor theme colors

**Objective:** Keep editor-theme selection for the code editor while making Zircle chrome consistently use its own palette.

**Files:**
- Modify: `app/src/main/kotlin/com/blacksquircle/ui/application/extensions/ThemeExtensions.kt`

**Step 1:** Choose `Colors.lightColors()` or `Colors.darkColors()` based on selected editor theme type.

**Step 2:** Do not map individual `ColorScheme` color fields into `Colors.dynamicColors()`.

**Step 3:** Add/update a unit test if an existing test seam exists; otherwise compile the app and inspect the diff to prove editor-theme assets were not touched.

### Task 3: Verify and package

**Objective:** Produce a release-quality Android 16-safe Zircle APK.

**Commands:**
```bash
./gradlew :app:compileFossDebugKotlin -PappId=com.zino.zircle --no-daemon --console=plain
./gradlew :app:assembleFossRelease -PtargetSdk=35 -PappId=com.zino.zircle --no-daemon --console=plain
```

**Verification:** Re-sign with the existing Zircle certificate, run `apksigner verify --verbose --print-certs`, check v1 META-INF signature entries, validate 16 KB alignment with `zipalign -c -P 16 -v 4`, inspect package/target SDK with `aapt2 dump badging`, calculate SHA-256, and save the APK under `releases/` without sending it through Telegram.
