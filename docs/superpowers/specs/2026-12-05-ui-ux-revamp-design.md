# CloudStream UI/UX Revamp Design Document

**Date:** 2026-12-05  
**Target Repo:** `recloudstream/cloudstream` (fork-friendly architecture)  
**Scope:** Project — Phone & Tablet UI/UX Modernization + Inline Provider Switcher

---

## 1. Intent & Why

CloudStream's core streaming, extension, and playback capabilities are strong, but the Android UI currently feels dated ("like a 2001 app") due to:
- Mixed legacy XML styling in `app/src/main/res/values/styles.xml` (combining `Theme.Material3.Dark.NoActionBar` with `android:Widget.Holo.Button`, `Theme.AppCompat.Dialog.Alert`, `Widget.PopupMenu`, and `MaterialComponents` M2 styles).
- An obtrusive floating `ExtendedFloatingActionButton` (`home_api_fab`) on mobile Home (`app/src/main/res/layout/fragment_home.xml`) for switching providers, whereas TV/tablet layouts already place `home_change_api` inline before `home_switch_account`.
- Abrupt screen transitions, inconsistent surface elevations, and static XML list headers.

The goal is to make CloudStream **feel smooth, cohesive, and modern like contemporary streaming apps** while **keeping its familiar flows** and **preserving easy upstream merges** for `:library`, extractors, plugins, TV layouts, and video playback.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
1. **Inline Provider Switcher:** Remove `home_api_fab` on mobile and place a translucent `[Icon] Provider Name ▾` pill button in the Home top bar **before** the quick action icons and Account avatar (matching the user's reference layout). Tapping it opens a smooth, searchable provider-selection modal bottom sheet.
2. **Modern Home Screen Experience:** Full-bleed Hero Banner carousel with smooth bottom scrim fade, bold title/metadata, high-contrast `Watch` pill button + pagination dots, tinted `Categories` pills, horizontal `Latest Updates` / `Popular` card rows with `View more >` links, and a floating pill bottom navigation dock.
3. **Unified Material 3 Theme & Smooth Motion:** Eliminate `Holo`, `AppCompat`, and M2 style leftovers in `styles.xml`; bridge CloudStream's existing user theme preferences (including AMOLED mode and custom accent colors) into a unified Material 3 `ColorScheme`, typography, and shape system; add fluid transitions, springy sheets, and polished shimmer loading states.
4. **Core Browsing Polish:** Bring `Search`, `Library`, and `Details/Result` screens into the same Compose Material 3 + MVI visual language so the primary user journey feels seamless end-to-end.

### Non-Goals
- Rewriting `:library` or changing extension/plugin APIs (`MainAPI`, `LoadResponse`, `HomePageResponse`).
- Rewriting ExoPlayer (`CS3IPlayer` / `PlayerView`), Chromecast, PiP, or hardware gesture internals.
- Rewriting Android TV (`fragment_home_tv.xml`, `activity_main_tv.xml`) or Desktop (`:desktopApp`) in this phase.
- Adding net-new media features (e.g., social watch parties) beyond UI/UX modernization of existing capabilities.

### Anti-Goals
- Breaking existing community extensions or crashing older Android TV / FireStick devices (`API < 26`).
- Creating a fork so divergent in business logic that upstream extractor/scraper/bugfix commits cannot be merged cleanly.

---

## 3. Technical Constraints

1. **SDK & Device Targets:** `minSdk = 23` (Android 6.0), `targetSdk = 36`, `compileSdk = 37` (`gradle/libs.versions.toml`). Must support Phones, Tablets (`sw600dp` / navigation rail), and Android TV (`leanback` + `touchscreen required="false"` in `AndroidManifest.xml`).
2. **Strict Dependency Pins:** Do not bump pinned `minSdk 23`-sensitive dependencies (`jacksonModuleKotlin = 2.13.1`, `rhino = 1.8.1`, `coil = 3.3.0`) in `gradle/libs.versions.toml`.
3. **Architecture Alignment (`COMPOSE.md`):** Follow CloudStream's MVI pattern (singular immutable UI state + sealed event class) and use KMP-compatible libraries (`compose-material3`, `coil3`, `kotlinx-collections-immutable`) already present in `app/build.gradle.kts`, matching existing Compose screens like `AccountScreen.kt` and `SubtitlesScreen.kt`.
4. **Theme Bridging:** Respect user-selected themes (AMOLED black, Dark, custom accent colors) stored in CloudStream preferences rather than hardcoding a single static palette.
5. **Fork Mergeability:** Keep ViewModels, repositories, `:library`, and `utils/` logic untouched wherever possible; swap only the UI layer via thin state adapters.

---

## 4. Approaches Considered

### Approach 1: Material 3 & Motion Polish in XML Only
- Move `home_api_fab` inline in `fragment_home_head.xml`, clean up `styles.xml`, and add Fragment/RecyclerView transitions.
- *Trade-offs:* Lowest risk and fastest, but leaves core screens on legacy XML instead of advancing the Compose MVI migration in `COMPOSE.md`, and limits fluid hero/carousel/sheet animations.

### Approach 2: Hybrid — Unified Theme + Migrate Core Browsing Screens to Compose M3 *(Selected — Agent Call)*
- Clean up `styles.xml` and navigation transitions globally so legacy/settings/dialog screens immediately look cohesive.
- Migrate Phone/Tablet core browsing screens (`Home`, `Provider Switcher Sheet`, `Search`, `Library`, `Details/Result`) to Compose Material 3 + MVI on top of existing ViewModels/repositories.
- Keep Android TV layouts (`fragment_home_tv.xml`) and Video Player internals untouched for stability and clean upstream merges.
- *Trade-offs:* Delivers the modern, smooth streaming experience where users spend 90% of their time while keeping TV, player, and `:library` aligned with upstream.

### Approach 3: Full Compose Rewrite (All Screens + TV + Player Overlays)
- Rewrite every XML screen, TV D-pad layout, and player overlay into Compose at once.
- *Trade-offs:* High risk of TV focus and player regressions, plus heavy upstream merge conflicts across the entire repository.

**Decision:** **Approach 2 (Hybrid)** is selected because the user wants a modern, smooth feel while keeping upstream CloudStream updates manageable in a fork.

---

## 5. Design Specification

### 5.1 Home Screen (Phone & Tablet)
Based on the user's reference layout while preserving existing CloudStream behavior, text, and ViewModel data:
- **Overlaid Translucent Top Bar:**
  - **Left:** Provider Switcher pill (`[Provider Icon/Badge] [Provider Name] ▾`), dark translucent surface (`surfaceContainerHigh` at ~70% alpha + subtle 1px border). Replaces `home_api_fab` completely on mobile.
  - **Right (in order):** Quick action icons (e.g., Search / Random if enabled) -> **Account Avatar** (rounded/circular profile picture).
- **Full-Bleed Hero Carousel:**
  - Edge-to-edge backdrop image (`HorizontalPager`) extending behind the status bar, with a smooth multi-stop vertical gradient scrim fading into the background surface.
  - Overlay content: Bold title, existing metadata (`Type · Provider` / `Quality` from `SearchResponse` — no extra network fetches), existing primary Play/Watch CTA (`home_preview_play` behavior preserved) + Bookmark/Info actions, and horizontal pager indicator dots.
- **Content Rows:**
  - Existing `Continue Watching` and `mainPage` section headers with `View more >` action on the right (no net-new `Categories` API; existing filter/header behavior preserved).
  - Landscape/poster cards with `12dp–16dp` corner radius, subtle surface border, optional progress bar for Continue Watching, and clean single-line/two-line title below.
- **Global Navigation Shell (Phone Floating Pill Dock & Tablet Rail):**
  - **5 existing tabs only:** `Home`, `Search`, `Library`, `Downloads`, `Settings` (no net-new `Discover` tab).
  - Hosted globally in `MainActivity` for non-TV devices so the floating pill dock (Phone) or Material 3 Navigation Rail (`sw600dp+` non-TV Tablets) stays consistent across all tabs, including unmigrated `Downloads` and existing Compose `Settings`, with proper `WindowInsets` and `cast_mini_controller_holder` clearance.
  - Android TV (`isLayout(TV)`) remains untouched on its existing TV XML layouts.

### 5.2 Provider Selection Screen (Modal Bottom Sheet)
Triggered by tapping the `[Icon] Provider Name ▾` pill on Home:
- **M3 `ModalBottomSheet`** with drag handle, title (`Switch Provider`), and a `Manage` shortcut to extensions/repositories.
- **Instant Search Bar** at the top to filter installed providers by name or language.
- **Pinned / Recent Chips** row for 1-tap switching between favorite providers.
- **Installed Providers List** grouped or badged with provider icon, name, language/type subtitle, active checkmark indicator, and pin toggle (`★`).
- Selecting a provider dismisses the sheet smoothly and triggers a crossfade/shimmer reload on Home.

### 5.3 Unified Theme & Design System (`styles.xml` + Compose `CloudStreamTheme`)
- **XML Cleanup:** Replace `android:Widget.Holo.Button`, `Theme.AppCompat.Dialog.Alert`, `Widget.PopupMenu`, and `MaterialComponents` (M2) styles in `styles.xml` with `Theme.Material3.Dark.NoActionBar` / `Widget.Material3.*` equivalents so Preferences, Dialogs, and TV screens share modern rounded corners and contrast.
- **Compose `CloudStreamTheme`:** Bridge existing user theme preferences (Dark, AMOLED true-black `#000000`, custom accent color) into Material 3 `ColorScheme`, `Typography`, and `Shapes`.
- **Motion & Loading:** Standardize spring-based sheet/dialog transitions, `AnimatedContent` for provider switches, and smooth Compose shimmer placeholders matching the final card geometry.

### 5.4 Secondary Browsing Screens (Compose M3 + MVI)
- **Search:** Persistent rounded search bar, recent searches / quick provider filter chips, and responsive poster grid, keeping existing search behavior and text.
- **Library:** Scrollable Material 3 filter chips/tabs covering **all** existing statuses (`Watching`, `Plan to Watch`, `On Hold`, `Completed`, `Dropped`) plus external Sync Lists (AniList/MAL/Simkl) so no existing features are lost, with a clean poster grid.
- **Details / Result:** Full-bleed collapsing backdrop header, clear Watch/Resume CTA, horizontal episode/season selector, and smooth bottom sheets for source/subtitle selection.

---

## 6. Left to the Builder

- Exact Compose package/file placement within `app/src/main/java/com/lagradost/cloudstream3/ui/` (and any shared MVI base classes).
- Mapping exact existing `HomeViewModel` / `SearchViewModel` / `ResultViewModel` LiveData/StateFlow outputs into immutable Compose UI state classes.
- Exact dp spacing, scrim gradient stops, and responsive column counts for `sw600dp` tablets vs. phones.
- Incremental rollout order across screens and unit/UI verification strategy.
