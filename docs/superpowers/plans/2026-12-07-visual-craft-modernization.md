# CloudStream Visual Craft Modernization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eliminate all 6 active XML UI buckets and modernize CloudStream's visual craft (translucent glass surfaces, depth, cohesive rounded icons, softer geometry) under one unified `CloudStreamTheme` without changing navigation or feature behavior.

**Architecture:** Build reusable glass surface primitives (`GlassSurface`, `GlassCard`, `GlassModalSheet`, `Modifier.glassSurface`) and modern rounded icons in `shared/` + `app/`, then replace each legacy XML bucket in priority order while wiring to existing ViewModels, LiveData/StateFlow, and navigation actions. Preserve `CloudStreamTheme.isTv` D-pad focusability and API < 31 translucent fallbacks throughout.

**Tech Stack:** Kotlin Multiplatform (`:shared`), Jetpack Compose Material 3, AndroidX Navigation, ViewModels/LiveData, Gradle (`:app:assembleStableDebug`), `adb` verification on Galaxy S24 (`RZCY81YB9ZE`).

**Spec:** [2026-12-07-visual-craft-modernization-design.md](file:///home/vishu/.gemini/antigravity/scratch/cloudstream/docs/superpowers/specs/2026-12-07-visual-craft-modernization-design.md)

## Global Constraints
- Preserve 100% of existing navigation destinations, ViewModel logic, `:library`, and extension compatibility.
- Every new Compose UI must read colors/shapes/spacing exclusively from `CloudStreamTheme.colors`, `CloudStreamTheme.shapes`, `CloudStreamTheme.spacing` (zero hardcoded theme colors or XML `?attr` dependencies).
- API < 31 fallback: use tuned translucent dark surface (`0.82f–0.90f`) + hairline specular border (`onBackground.copy(alpha = 0.12f)`) + scrim so glass looks crisp on all Android versions and over live video.
- Support TV D-pad focus (`Modifier.tvFocus(...)`) and both portrait/landscape orientations.
- Verify every task by building `:app:assembleStableDebug` (`ANDROID_HOME=/home/vishu/Android/Sdk`) and visually inspecting on Galaxy S24 (`RZCY81YB9ZE`).

## Review Focus
- **Contrast over bright video/posters:** Glass panels in Player (`Subtitles`, `Sources`, `Tracks`) and Detail (`ResultScreen`) must remain readable over pure white video frames.
- **Dialog/Sheet window insets & IME:** Input sheets (`bottom_input_dialog`, `add_repo_input`, `lock_pin_dialog`) must resize cleanly with the soft keyboard (`imePadding()`) and respect `navigationBarsPadding()`.
- **Long lists inside modal sheets:** Provider Switcher and Episode lists with 50+ items must scroll smoothly inside `GlassModalSheet` without clipping the header or drag handle.
- **TV D-pad traversal:** Replacing XML dialogs/screens must not trap or lose focus on TV layouts (`isTv == true`).
- **Dynamic theme switching:** Switching themes in Settings UI must immediately recolor all new glass surfaces, icons, and sheets without restart.

---

### Task 1: Shared Glass Primitives & Modern Rounded Icon Refresh

**Files:**
- Create: `shared/src/commonMain/kotlin/com/lagradost/cloudstream4/compose/components/GlassSurface.kt`
- Modify: `shared/src/commonMain/kotlin/com/lagradost/cloudstream4/theme/Scheme.kt`
- Modify: `shared/src/commonMain/kotlin/com/lagradost/cloudstream4/theme/Shapes.kt`
- Modify: `app/src/main/res/drawable/` (refresh legacy vector icons while preserving resource names)

**Interfaces:**
- Produces:
  - `GlassSurface(modifier, shape, alpha, borderAlpha, content)`
  - `GlassModalSheet(onDismissRequest, title, modifier, content)`
  - `Modifier.glassSurface(shape, alpha, borderAlpha): Modifier`

- [ ] **Step 1: Add glass surface & specular border tokens to `Scheme.kt` and pill/squircle tokens to `Shapes.kt`**
- [ ] **Step 2: Implement `GlassSurface.kt` (`GlassSurface`, `GlassCard`, `GlassModalSheet`, `Modifier.glassSurface`) in `:shared`**
- [ ] **Step 3: Audit & refresh legacy 2016-era drawable vectors (`netflix_download`, `home_icon_*`, `library_icon*`, `settings_icon_*`, `search_icon`, `ic_baseline_arrow_*`) to cohesive modern rounded strokes**
- [ ] **Step 4: Build `:app:assembleStableDebug` and verify on S24**

---

### Task 2: Player Sub-Dialogs & Overlays (Bucket 1 — 25 XMLs)

**Files:**
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/player/PlayerDialogsCompose.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/player/FullScreenPlayer.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/player/GeneratorPlayer.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/player/PlayerOverlayScreen.kt`

**Interfaces:**
- Consumes: `GlassSurface`, `GlassModalSheet`, `CloudStreamTheme`
- Produces: Compose translucent glass overlays for `Subtitles` (with `Sync Subtitles` pill button before encoding, load from file, search online, subtitle styling), `Sources`, `Tracks` (video/audio), `Playback Speed`, `Subtitle Offset`, `Source Priority`, `Quality Profiles`, `Episodes` overlay, and `Extra Brightness`.

- [ ] **Step 1: Build translucent glass Compose overlays for `Subtitles`, `Sources`, `Tracks`, `Playback Speed`, and `Subtitle Offset` wired to existing `FullScreenPlayer` / `GeneratorPlayer` callbacks**
- [ ] **Step 2: Migrate `Episodes` overlay, `Online Subtitles`, `Source Priority`, and `Quality Profiles` dialogs to `GlassModalSheet` / glass overlay**
- [ ] **Step 3: Remove legacy XML dialog inflations from `FullScreenPlayer.kt` and `GeneratorPlayer.kt`**
- [ ] **Step 4: Build `:app:assembleStableDebug`, test Subtitles/Sources/Tracks/Episodes on S24 during playback, and verify screenshot**

---

### Task 3: App-Wide Sheets, Dialogs & Popups (Bucket 2 — 27 XMLs)

**Files:**
- Create: `app/src/main/java/com/lagradost/cloudstream3/utils/ComposeDialogHelper.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/utils/SingleSelectionHelper.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/MainActivity.kt` (Long-press preview, Confirm Exit)
- Modify: `app/src/main/java/com/lagradost/cloudstream3/CommonActivity.kt` (Toast / Lock PIN / Loading)

**Interfaces:**
- Consumes: `GlassModalSheet`, `GlassSurface`, `CloudStreamTheme`
- Produces: Drop-in Compose replacements for `showBottomDialog`, `showMultiDialog`, `showDialog`, `showNginxTextInputDialog`, `showPreviewPopupDialog`, `showConfirmExitDialog`, `lock_pin_dialog`, `add_repo_input`, `add_site_input`, `stream_input`, `device_auth`, and `toast`.

- [ ] **Step 1: Replace `SingleSelectionHelper.kt` (`BottomSheetDialog` / `AlertDialog`) with `GlassModalSheet` Compose dialogs (fixing Provider Switcher, Sort, Bookmark, Multi-select)**
- [ ] **Step 2: Replace `MainActivity.showPreviewPopupDialog()` (`BottomResultviewPreviewBinding`) and `showConfirmExitDialog()` with Compose `GlassModalSheet` / glass dialog**
- [ ] **Step 3: Replace remaining utility XML dialogs (`bottom_input_dialog`, `bottom_text_dialog`, `lock_pin_dialog`, `stream_input`, `add_repo_input`, `add_site_input`, `add_remove_sites`, `device_auth`, `dialog_loading`, `compressor_dialog`, `toast`)**
- [ ] **Step 4: Build `:app:assembleStableDebug` and verify Provider Switcher + Long-Press Preview on S24**

---

### Task 4: Downloads Tab & Queue (Bucket 3 — 10 XMLs)

**Files:**
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/download/DownloadScreen.kt`
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/download/DownloadChildScreen.kt`
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/download/DownloadQueueScreen.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/download/DownloadFragment.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/download/DownloadChildFragment.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/download/DownloadQueueFragment.kt`

- [ ] **Step 1: Implement `DownloadScreen.kt` with modern glass storage gauge, stream/queue pill buttons, downloaded cards, and multi-select delete bar**
- [ ] **Step 2: Implement `DownloadChildScreen.kt` and `DownloadQueueScreen.kt` wired to `DownloadViewModel` & `DownloadQueueManager`**
- [ ] **Step 3: Host Compose screens in the 3 fragments with `CloudStreamThemeAppSettings` and floating nav bar bottom padding**
- [ ] **Step 4: Build `:app:assembleStableDebug` and verify Downloads tab on S24**

---

### Task 5: Account Switcher & Management (Bucket 4 — 8 XMLs)

**Files:**
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/account/AccountSwitcherSheet.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/account/AccountHelper.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/account/AccountSelectActivity2.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/account/AccountScreen.kt`

- [ ] **Step 1: Replace `showAccountSelectLinear` (`account_select_linear.xml`) and `account_switch.xml` with `GlassModalSheet` account switcher**
- [ ] **Step 2: Migrate `account_edit_dialog.xml`, `add_account_input.xml`, and `account_managment.xml` to unified Compose glass dialogs/screens**
- [ ] **Step 3: Build `:app:assembleStableDebug` and verify Account Switcher on S24**

---

### Task 6: First-Run Setup Wizard (Bucket 5 — 5 XMLs)

**Files:**
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/setup/SetupScreens.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/setup/SetupFragmentLanguage.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/setup/SetupFragmentLayout.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/setup/SetupFragmentMedia.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/setup/SetupFragmentProviderLanguage.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/setup/SetupFragmentExtensions.kt`

- [ ] **Step 1: Implement unified Compose setup step scaffold (`SetupStepScaffold`) with step indicator, glass selection cards, and Next/Skip pill buttons**
- [ ] **Step 2: Wire all 5 setup fragments to `SetupScreens.kt` preserving existing preference/language/layout/extension logic**
- [ ] **Step 3: Build `:app:assembleStableDebug` and verify setup screens**

---

### Task 7: Remaining Sub-Screens & Tools (Bucket 6)

**Files:**
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/quicksearch/QuickSearchScreen.kt`
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/home/ExpandedGridScreen.kt`
- Create: `app/src/main/java/com/lagradost/cloudstream3/ui/settings/plugins/PluginsComposeScreen.kt`
- Modify: `QuickSearchFragment`, `HomeExpandedFragment` / `SearchFragment`, `PluginsFragment`, `PluginDetailsFragment`, `TestingFragment`, `Logcat` dialog

- [ ] **Step 1: Migrate `QuickSearch` and "View more" expanded grids (`home_result_grid_expanded`, `home_episodes_expanded`) to Compose**
- [ ] **Step 2: Migrate `Plugins`, `PluginDetails`, `TestingFragment`, and `Logcat` dialog to Compose**
- [ ] **Step 3: Build `:app:assembleStableDebug` and verify**

---

### Task 8: Polish Existing Compose Screens in Place (Settings, Detail, Extensions)

**Files:**
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/settings/SettingsFragmentScreen.kt` & sub-screens (`SettingsGeneralScreen`, `SettingsPlayerScreen`, `SettingsUIScreen`, `SettingsAccountScreen`, `SettingsUpdatesScreen`, `SubtitlesScreen`, `ChromecastSubtitlesScreen`)
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/result/ResultScreen.kt`
- Modify: `app/src/main/java/com/lagradost/cloudstream3/ui/settings/extensions/ExtensionsScreen.kt`

- [ ] **Step 1: Polish `SettingsFragmentScreen` & preference widgets (soft rounded `20.dp` glass/elevated group cards, sleek pill search bar, modern icons, cleaner spacing)**
- [ ] **Step 2: Polish `ResultScreen` (subtle ambient backdrop glow, glass action pills, refined episode/season cards)**
- [ ] **Step 3: Polish `ExtensionsScreen` (glass repository/plugin cards and pill badges)**
- [ ] **Step 4: Build `:app:assembleStableDebug`, install on Galaxy S24, and capture end-to-end verification screenshots**
