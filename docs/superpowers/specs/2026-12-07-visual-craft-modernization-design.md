# CloudStream Visual Craft Modernization — Design Spec

**Date:** 2026-12-07  
**Status:** Approved (Full-App Unified Theme & XML Elimination)  
**Scope:** Project (All 6 XML buckets + Compose screen polish)

---

## 1. Intent & Why

CloudStream's navigation, screen hierarchy, and feature placement already work well. Previous Compose Material 3 migration modernized the *rendering engine*, but much of the app still carries CloudStream's legacy visual identity: flat boxy dark-gray rectangles, opaque 2018-era XML popups, and dated vector icons.

This project upgrades **only the visual craft** — depth, translucency/glassmorphism, softer geometry, cohesive modern rounded iconography, and tactile polish — while keeping **100% of existing navigation, screen structure, and user flows untouched**.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- **One Unified Theme Across 100% of UI:** Every screen, dialog, bottom sheet, player overlay, account picker, download manager, and setup wizard renders in Compose using `CloudStreamTheme` tokens — so changing or adding themes works everywhere seamlessly without legacy XML `?attr` dependencies.
- Introduce a cohesive **frosted/translucent glass surface language** (`GlassSurface`, `GlassCard`, `GlassSheet`) with real backdrop blur on Android 12+ (`RenderEffect`) and clean high-contrast translucent fallback on older Android versions.
- Refresh **legacy iconography** across navigation, home/detail actions, player controls, settings, and downloads with cohesive modern rounded icons.
- **Eliminate all 6 active XML UI buckets:**
  1. **Player Sub-Dialogs & Overlays** (`Subtitles`, `Sources`, `Tracks`, `Playback Speed`, `Subtitle Offset`, `Online Subtitles`, `Source Priority`, `Quality Profiles`, `Episodes` overlay, `Extra Brightness`).
  2. **App-Wide Sheets & Popups** (`SingleSelectionHelper` Provider Switcher / Sort / Bookmark / Multi-select, `Long-Press Poster Preview`, `Confirm Exit`, `Lock PIN`, `Input/Text/Loading` dialogs, `Stream/Repo/Site` inputs, `Device Auth`, `Toast`).
  3. **Downloads & Queue** (`DownloadFragment`, `DownloadChildFragment`, `DownloadQueueFragment`, storage bar, episode/movie cards, multi-select delete).
  4. **Account Switcher & Management** (`AccountSelectActivity2`, `showAccountSelectLinear`, edit/add account dialogs).
  5. **First-Run Setup Wizard** (`Language`, `Layout`, `Media`, `Provider Languages`, `Extensions`).
  6. **Remaining Sub-Screens & Tools** (`QuickSearch`, `Expanded` "View more" grids, `Plugins` / `Plugin Details`, `Testing`, `Logcat`, and TV `NavigationRail` / shell polish).
- Polish existing Compose screens (**Settings**, **Detail (`ResultScreen`)**, **Extensions**) *in place* with the new glass tokens, softer geometry, and refreshed icons — without changing navigation or feature placement.

### Non-Goals
- Changing bottom navigation tabs, Home section order, or where buttons live.
- Cloning another streaming app's layout (CloudStream keeps its own identity).
- Modifying `:library`, provider APIs, ViewModels' business logic, or playback engine behavior.

### Anti-Goals
- Low-contrast "muddy" glass where text or controls become hard to read over bright video frames or posters.
- Heavy blur/animations that drop frames on mid-range phones or break D-pad focus on Android TV.

---

## 3. Constraints & Technical Decisions

1. **Android Compatibility:** `RenderEffect.createBlurEffect` is API 31+ (Android 12+). On API < 31 (and inside `Dialog`/overlay windows where `RenderEffect` cannot sample behind-window video frames), use a tuned translucent dark surface (`alpha 0.82f–0.90f`), subtle top-edge specular highlight (`Color.White.copy(alpha = 0.10f)`), and soft scrim so glassmorphism looks crisp on every device and over live video.
2. **Runtime Theme Compatibility:** All glass tints, accent highlights, and borders must derive from `CloudStreamTheme.colors` (`background`, `surfaceVariant`, `primary`, `border`) so user-selected themes continue to work seamlessly.
3. **TV & Portrait/Landscape Safety:** All new sheets/overlays must respect `CloudStreamTheme.isTv`, support D-pad focus rings via `Modifier.tvFocus(...)`, and handle landscape/portrait player bounds cleanly.

---

## 4. Approaches Considered

- **Approach A — Visual Craft Upgrade: Glass Tokens + Modals + Screen Polish *(Selected)***  
  Define shared glass surface tokens and modern icons once in `shared/`, then apply them across (1) Player sub-dialogs, (2) App-wide sheets/popups, and (3) Settings, Detail, and Downloads in place.  
  *Trade-off:* Medium multi-phase project, but eliminates every visual seam so the whole app feels cohesive.
- **Approach B — Popups & Icons Only**  
  Replace only XML dialogs (`Provider Switcher`, player sub-dialogs) without touching Settings, Detail, or Downloads.  
  *Trade-off:* Faster, but leaves Settings, Detail, and Downloads looking flat/boxy.
- **Approach C — Full Layout Redesign**  
  Re-architect Home, Search, Detail, and Settings layouts from scratch.  
  *Trade-off:* Violates the requirement to preserve CloudStream's existing layout and navigation.

---

## 5. Architecture & Phased Plan

### Phase 1: Glass Surface Tokens, Modifiers & Icon Refresh
- **Shared Theme (`shared/src/commonMain/.../theme/` & `compose/components/`):**
  - Add `GlassStyle` / `GlassSurface` / `GlassModalSheet` primitives: translucent dark surface (`surfaceVariant.copy(alpha = 0.78f–0.88f)`), subtle `1.dp` gradient/specular border (`onBackground.copy(alpha = 0.12f)` top -> `0.04f` bottom), soft shadow elevation, and `RoundedCornerShape(24.dp–28.dp)` for sheets/dialogs and `RoundedCornerShape(16.dp–20.dp)` for cards.
  - Add `Modifier.glassSurface(...)` helper for consistent reuse.
- **Iconography Audit & Refresh (`app/src/main/res/drawable/`):**
  - Replace dated 2016-era icons (`netflix_download`, old outline settings/library/search/player icons, boxy chevrons) with clean, uniform-stroke modern rounded vector icons while keeping existing resource names where XML/TV layouts reference them (zero breakage).

### Phase 2: Player Sub-Dialogs & Overlays (Translucent Glass)
- **Target Files:** `FullScreenPlayer.kt`, `GeneratorPlayer.kt`, `PlayerOverlayScreen.kt`, `player_select_source_and_subs.xml`, `player_episode_overlay`.
- **Visual Upgrade:**
  - Convert/wrap **Subtitles**, **Sources**, **Tracks**, **Playback Speed**, and **Episodes** overlays into translucent frosted-glass floating panels/sheets over the dimmed video frame (`playerScrim` + glass card with `0.80f`–`0.85f` surface opacity + specular hairline border).
  - Style subtitle encoding, `Sync Subtitles`, `Load from file`, `Search online`, quality/source rows, and audio/video track pills as modern rounded pill rows with clear active-accent indicators (`colors.primary`).
  - Keep every existing callback, subtitle sync offset, encoding selector, and episode selection behavior 100% identical.

### Phase 3: App-Wide Sheets & Popups
- **Target Files:** `SingleSelectionHelper.kt`, `MainActivity.kt` (`BottomResultviewPreviewBinding`), `AccountHelper.kt`.
- **Visual Upgrade:**
  - **Provider Switcher & Single/Multi-Selection Sheets (`showBottomDialog`):** Replace legacy `BottomSheetDialog` XML lists with a translucent glass Compose modal sheet featuring a drag handle, rounded option pills, active check/accent pill, and smooth open/close motion.
  - **Account Switcher (`showAccountSelectLinear`):** Modern glass sheet with circular avatar badges and active account pill.
  - **Long-Press Poster Preview:** Frosted-glass preview card with rounded poster, pill metadata chips, and glass action buttons (`Bookmark`, `Favorite`, `Subscribe`, `More Info`).

### Phase 4: Polish Existing Screens in Place (Settings, Detail, Downloads)
- **Settings (`SettingsFragmentScreen.kt` + sub-screens):**
  - Replace boxy bordered rectangles with soft glass/elevated grouped containers (`20.dp` radius, hairline border, generous internal padding), sleek pill search bar, modern rounded icons, and refined typography/divider contrast.
- **Detail (`ResultScreen.kt`):**
  - Add subtle ambient color wash extracted/sampled from the poster backdrop behind the hero area, glassmorphic action pills (`Play`, `Bookmark`, `Download`, `Trailer`), and cleaner episode/season cards with soft progress indicators.
- **Downloads (`DownloadFragment.kt` / `DownloadChildFragment.kt` -> `DownloadScreen.kt`):**
  - Migrate the Downloads tab UI to Compose matching the exact existing flows (storage bar, stream button, queue button, downloaded series/movie cards, multi-select delete mode), rendered with modern glass storage gauge, rounded media cards, and updated icons.

---

## 6. Verification Plan
- Build `:app:assembleStableDebug` after each phase.
- Install and visually inspect on Galaxy S24 (`RZCY81YB9ZE`) via `adb` screenshots covering:
  - Player Subtitles, Sources, Tracks, and Episodes overlays over live playback.
  - Home Provider Switcher sheet and Long-Press Preview.
  - Settings, Detail, and Downloads screens in portrait & landscape.
