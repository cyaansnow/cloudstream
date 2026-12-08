# CloudStream Design System Specification

> **Status:** Canonical Design System Spec (Prompt 2)  
> **Scope:** Phone, Tablet / Landscape, and Android TV (10-foot UI) across Jetpack Compose (`shared/src/commonMain/kotlin/com/lagradost/cloudstream4/`) and XML View bridges (`app/src/main/res/values/`).  
> **Aesthetic Direction:** Cinematic dark-first media interface inspired by Netflix's content-forward hierarchy, Apple TV's editorial spacing and surface clarity, and Jellyfin's structured library/metadata density — built natively on CloudStream's existing `CloudStreamTheme` and `CloudStreamColorScheme`.

---

## 1. Color System

### 1.1 Integration with `CloudStreamTheme` & `CloudStreamColorScheme`

CloudStream's Compose layer (`shared/.../theme/Theme.kt`, `Scheme.kt`, `Palette.kt`) uses `CloudStreamColorScheme` mapped to Material 3 `MaterialTheme.colorScheme` so that all screens automatically support:
- **Theme Modes (`CloudStreamThemeMode`):** `Dark` (default `#111111`), `Amoled` (`#000000`), `AmoledLight` (`#000000` + `#121212` elevated variant), `Light`, `Dracula`, `Lavender`, `SilentBlue`, `FollowSystem`, and `Dynamic` (Material You on Android 12+).
- **User-Selectable Accent Bridge (`CloudStreamPrimaryColor`):** 22 user-selectable primary accents (`NORMAL` `#3D50FA` through `DYNAMIC` / `DYNAMIC_TWO`) injected into `CloudStreamColorScheme.primary` -> `MaterialTheme.colorScheme.primary` (and XML `?attr/colorPrimary` via `OverlayPrimaryColor*` in `styles.xml`).

> [!IMPORTANT]
> Components **must** reference semantic tokens (`MaterialTheme.colorScheme.*` or `CloudStreamColorScheme` extensions) rather than hardcoded hex values so `Amoled`, `Light`, `Dracula`, `SilentBlue`, `Lavender`, and `Dynamic` modes continue to work without per-screen overrides.

### 1.2 Core Dark & AMOLED Surface Hierarchy

| Semantic Token | `MaterialTheme` / `CloudStreamColorScheme` | XML `?attr` | Default Dark Hex | AMOLED Hex | AMOLED Light Hex | Role |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Canvas / Base** | `colorScheme.background` | `?attr/primaryBlackBackground` | `#111111` | `#000000` | `#000000` | Root screen canvas, player backdrop, dialog container |
| **Surface Level 1 (Card / Container)** | `colorScheme.surfaceContainer` | `?attr/boxItemBackground` | `#161616` | `#000000` | `#0B0B0C` | Media cards, list rows, grouped settings blocks |
| **Surface Level 2 (Chrome / Bar)** | `colorScheme.surface` | `?attr/iconGrayBackground` | `#1C1C20` | `#000000` | `#121212` | Top app bars, status/header chrome, subtle icon wells |
| **Surface Level 3 (Elevated / Sheet)** | `colorScheme.surfaceVariant` | `?attr/primaryGrayBackground` | `#2B2C30` | `#000000` | `#121212` | Bottom nav/rail, bottom sheets, search fields, secondary buttons |
| **Surface Level 4 (Interactive Hover/Focus)** | `surfaceVariant` + `onBackground @ 8%` | — | `#38393E` | `#141416` | `#1E1E22` | TV focused card fill, pressed row state |
| **Hairline Divider / Border** | `onBackground @ 10%` | — | `#1AE9EAEE` | `#26E9EAEE` | `#1FE9EAEE` | Card/sheet separation (essential in pure `#000000` AMOLED) |

*Note: In `Amoled` mode where `background`, `surface`, `surfaceContainer`, and `surfaceVariant` all resolve to `#000000`, structural separation **must** rely on `1dp` hairline borders (`onBackground @ 12%`–`15%`) and spacing rather than tonal fill contrast alone.*

### 1.3 Accent & Brand Colors

| Token | Default Hex | Source | Usage |
| :--- | :--- | :--- | :--- |
| **Primary Accent (Default)** | `#3D50FA` | `CloudStreamPrimaryColor.NORMAL` / `@color/colorPrimary` | Primary highlights, active progress, selected tab/filter accents, focus rings (user-overridable via `CloudStreamPrimaryColor`) |
| **Primary Accent Dark / Container** | `#3700B3` | `@color/colorPrimaryDark` | Pressed/tonal primary backing, TV type/quality pill fill |
| **Primary Accent Soft** | `primary @ 16%` | Computed (`primary.copy(alpha = 0.16f)`) | Navigation active pill tint, selected row tint, chip selection halo |
| **Secondary / Ongoing Accent** | `#F53B66` | `CloudStreamPalette.Ongoing` / `@color/colorOngoing` | Live/ongoing badges, subbed tag (`subColorBg`), destructive/recording indicators |
| **Dubbed Tag Accent** | `#3B65F5` | `@color/dubColorBg` | Dubbed episode/series badge |

### 1.4 Text & On-Color Tokens

| Token | `MaterialTheme` / Palette | Dark / AMOLED Hex | Light Mode Hex | Usage |
| :--- | :--- | :--- | :--- | :--- |
| **Text Primary** | `colorScheme.onBackground` | `#E9EAEE` | `#202125` | Titles, headings, primary body copy, focused labels |
| **Text High-Emphasis (Media Overlays)** | `Color.White` | `#FFFFFF` | `#FFFFFF` | Hero titles over artwork, player OSD timestamps & titles |
| **Text Secondary** | `colorScheme.onSurfaceVariant` | `#9BA0A4` | `#5F6267` | Metadata (year, duration, rating), subtitles, helper text |
| **Text Disabled / Muted** | `onBackground @ 38%` | `#61E9EAEE` | `#61202125` | Disabled controls, placeholder hints |
| **Icon Default** | `CloudStreamColorScheme.icon` | `#9BA0A6` | `#5F6267` | Unselected nav icons, metadata icons |
| **On Primary Accent** | `colorScheme.onPrimary` | `#FFFFFF` (or `#000000` on light accents like `WHITE`/`BANANA`) | `#FFFFFF` | Text/icons inside accent-filled buttons |
| **On High-Contrast CTA (`WhiteButton`)** | `colorScheme.surfaceVariant` / `#111111` | `#111111` on `#E9EAEE` | `#FFFFFF` on `#202125` | Primary "Play" / confirm CTA buttons |

### 1.5 Semantic Status Colors

| Status | Hex | XML / Palette Reference | Usage |
| :--- | :--- | :--- | :--- |
| **Success / Complete / Pass** | `#48E484` | `@color/colorTestPass` / `GreenApple` | Downloaded badge, provider test pass, sync success |
| **Error / Fail / Adult** | `#EA596E` / `#F53B66` | `@color/colorTestFail` / `@color/colorOngoing` | Network/extractor errors, provider test fail, destructive actions |
| **Warning / Partial** | `#FF9800` | `@color/colorTestWarning` | Slow/partial provider test, storage warnings |
| **Info / Synced** | `#3B65F5` | `@color/colorAccent` | Synced state (MAL/AniList), update available |

### 1.6 Overlays, Hero Scrims & Player Scrims

| Scrim Token | Gradient / Value | Usage |
| :--- | :--- | :--- |
| **Hero Bottom Scrim** | Vertical `0%` (`#00000000`) at 35% height -> `65%` (`#A6111111` / `background @ 65%`) at 75% -> `100%` (`background`) at 100% | Home & Detail hero backdrop transitions seamlessly into canvas |
| **Hero Left Scrim (TV / Landscape)** | Horizontal `background @ 92%` at 0% -> `background @ 55%` at 45% -> `#00000000` at 80% | Ensures 10-foot title/synopsis legibility over wide hero art |
| **Player Top / Bottom OSD Scrim** | Vertical `#CC000000` (80% black) -> `#00000000` (transparent) over `96dp` | Video player top bar & bottom seekbar/controls |
| **Poster Bottom Badge Scrim** | Vertical `#00000000` -> `#B3000000` (70% black) over bottom 35% of card | Episode progress bar & sub/dub/rating pills on poster cards |
| **Modal / Dialog Dim** | `#99000000` (60% black) | Backdrop behind dialogs and bottom sheets |

---

## 2. Typography

### 2.1 Font Family
- **Primary Typeface:** Product Sans / Google Sans (`AppFont.googleSans` in `shared/.../theme/Font.kt` via `Res.font.productsans_*`; `@font/google_sans` in XML `styles.xml`).
- **Numeric Style:** Use `fontFeatureSettings = "tnum"` (tabular numerals) for player timestamps (`00:42:18 / 01:54:00`), episode numbers, download sizes, and countdowns to prevent layout jitter.
- **Default Line-Height Baseline:** `1.3.em` across `AppFont.typography`, with tighter ratios (`1.15`–`1.20`) for large Display/Hero headings and `1.4` for multi-line synopses.

### 2.2 Type Scale (Phone vs Android TV)

| Token (`MaterialTheme.typography`) | Weight | Phone Size / Line Height | TV Size / Line Height | Letter Spacing | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`displayLarge`** | Bold (`W700`) | `32sp` / `38sp` | `40sp` / `46sp` | `-0.5sp` | Featured Hero title (Home / Detail) |
| **`displayMedium`** | Bold (`W700`) | `28sp` / `34sp` | `34sp` / `40sp` | `-0.25sp` | Secondary Hero / Setup welcome header |
| **`displaySmall`** | SemiBold (`W600` / `W700`) | `24sp` / `30sp` | `28sp` / `34sp` | `0sp` | Detail screen title (compact), Player title |
| **`headlineLarge`** | Bold (`W700`) | `22sp` / `28sp` | `26sp` / `32sp` | `0sp` | Top-level screen titles (Search, Library, Downloads, Settings) |
| **`headlineMedium`** | SemiBold (`W600` / `W500`) | `20sp` / `26sp` | `22sp` / `28sp` | `0sp` | Section headers, modal sheet titles |
| **`headlineSmall`** | Medium (`W500`) | `18sp` / `24sp` | `20sp` / `26sp` | `0sp` | Carousel rail headers ("Continue Watching", "Trending") |
| **`titleLarge`** | Medium (`W500`) | `17sp` / `22sp` | `19sp` / `25sp` | `0sp` | Dialog titles, season/source headers |
| **`titleMedium`** | Medium (`W500`) | `15sp` / `20sp` | `17sp` / `22sp` | `0.1sp` | Card titles (landscape/episode), settings row titles |
| **`titleSmall`** | Medium (`W500`) | `13sp` / `18sp` | `15sp` / `20sp` | `0.1sp` | Poster card titles (2-line max), tab labels |
| **`bodyLarge`** | Regular (`W400`) | `15sp` / `22sp` | `17sp` / `24sp` | `0.15sp` | Synopsis/description text, logcat/about copy |
| **`bodyMedium`** | Regular (`W400`) | `14sp` / `20sp` | `15sp` / `21sp` | `0.2sp` | Settings descriptions, episode summaries |
| **`bodySmall`** | Regular (`W400`) | `12sp` / `16sp` | `13sp` / `18sp` | `0.25sp` | Metadata rows (Year · Genre · Runtime), subtitles |
| **`labelLarge`** | Medium (`W500`) | `14sp` / `18sp` | `15sp` / `20sp` | `0.1sp` | Primary/Secondary button labels, nav rail labels |
| **`labelMedium`** | Medium (`W500`) | `12sp` / `16sp` | `13sp` / `17sp` | `0.3sp` | Filter chips, episode numbers, player OSD buttons |
| **`labelSmall`** | Bold (`W700`) | `10sp` / `13sp` | `11sp` / `14sp` | `0.5sp` | Micro-badges (`SUB`, `DUB`, `HD`, `EP 12`, `LIVE`) |

---

## 3. Spacing System

### 3.1 Base 4dp Scale & `MaterialTheme.padding` Mapping

| Token | Value | `MaterialTheme.padding` Equivalent | Usage |
| :--- | :--- | :--- | :--- |
| **`space-1` (xxs)** | `4dp` | `extraSmall` | Icon-to-label gap in badges, tight chip padding |
| **`space-2` (xs)** | `8dp` | `small` | Grid item spacing (Phone), chip-to-chip gap, metadata dot spacing |
| **`space-3` (sm)** | `12dp` | `mediumSmall` | Card internal padding, list item vertical gap, TV grid item gap |
| **`space-4` (md)** | `16dp` | `medium` | Standard Phone screen horizontal margin, card-to-card rail gap, dialog padding |
| **`space-5` (lg)** | `20dp` | — | Tablet/compact rail horizontal padding, bottom sheet internal padding |
| **`space-6` (xl)** | `24dp` | `large` | Section-to-section vertical rhythm, Tablet screen horizontal margin |
| **`space-8` (2xl)** | `32dp` | `extraLarge` | Major group separation (Hero -> First Rail, Settings category spacing) |
| **`space-12` (3xl)** | `48dp` | — | TV horizontal overscan safe margin, large empty-state vertical padding |

### 3.2 Screen Margins, Gutters & TV Overscan

| Form Factor | Horizontal Screen Margin | Vertical Safe Margin | Grid Column Gutter | Carousel Row Gap |
| :--- | :--- | :--- | :--- | :--- |
| **Phone (Portrait)** | `16dp` | System bars (`statusBars` + `navigationBars` + `70dp` bottom nav) | `8dp`–`12dp` | `20dp`–`24dp` |
| **Phone (Landscape) / Tablet** | `24dp` | `16dp` + system bars; `62dp`–`72dp` left rail clearance | `12dp` | `24dp` |
| **Android TV / Emulator** | `48dp` (or `24dp` inside `62dp`–`80dp` nav rail) | `27dp` top/bottom overscan safe area (+ user `overscan_key` px) | `16dp` | `28dp`–`32dp` |

---

## 4. Shape & Radius

| Component / Surface | Shape Token | Radius Value | Notes |
| :--- | :--- | :--- | :--- |
| **Poster Card (2:3)** | `RoundedCornerShape` | `10dp` (Phone) / `12dp` (TV) | Matches `dimens.xml` `rounded_image_radius` (`10dp`) & `Modifiers.kt` `RoundedShape()` |
| **Landscape / Episode Card (16:9)** | `RoundedCornerShape` | `10dp` (Phone) / `12dp` (TV) | Consistent with poster corners |
| **Hero Banner Card** | `RoundedCornerShape` | `16dp` (Phone card) / `0dp` (full-bleed TV) | Full-bleed edge-to-edge on TV; rounded card or full-bleed on Phone |
| **Primary & Secondary Buttons** | `CircleShape` (Pill) / `RoundedCornerShape` | `999dp` (Pill CTA) or `10dp` (Rectangular action) | Compose `Button` defaults to Pill; rectangular `10dp` for dense player/TV action grids |
| **Icon Buttons** | `CircleShape` | `999dp` | Circular ripple & TV focus ring |
| **Chips (Filter / Genre / Provider)** | `RoundedCornerShape` | `8dp` (rect) or `999dp` (pill) | `WhiteFilterChip` uses M3 `8dp` default; `ChipFilled` uses `10dp`–`16dp` |
| **Micro-Badges (`SUB`, `DUB`, `HD`)** | `RoundedCornerShape` | `4dp`–`6dp` | Compact corner radius for small metadata tags |
| **Search Bar / Text Fields** | `RoundedCornerShape` | `12dp` (standard) / `999dp` (pill search) | Zero underline (`focusedIndicatorColor = Transparent`) |
| **Navigation Active Pill** | `CircleShape` | `999dp` | `CustomIndicator` on `NavigationRailView` & `BottomNavigationView` |
| **Bottom Sheets** | `RoundedCornerShape` | `24dp` (topStart, topEnd), `0dp` (bottom) | Matches `rounded_dialog` aesthetic with cleaner M3 radius |
| **Dialogs (`AlertDialog`, `SingleSelectDialog`)** | `RoundedCornerShape` | `20dp` | High-contrast dark surface with optional `1dp` border |
| **Progress Bars & Seekbars** | `CircleShape` | `999dp` | Rounded track and active indicator caps |

---

## 5. Elevation & Shadows

Dark-first media apps avoid heavy drop shadows (which disappear on `#111111` and `#000000` backgrounds). Hierarchy is communicated through **tonal surface steps**, **hairline borders**, and **TV focus elevation**.

### 5.1 Tonal & Border Hierarchy

| Level | Surface | Border | Shadow | Usage |
| :--- | :--- | :--- | :--- | :--- |
| **Level 0 (Canvas)** | `background` | None | `0dp` | Main screen background |
| **Level 1 (Content Cards)** | `surfaceContainer` | `1dp` `onBackground @ 8%` (required in AMOLED) | `0dp` | Poster/episode cards, settings groups |
| **Level 2 (Persistent Chrome)** | `surface` / `surfaceVariant` | `1dp` top/side hairline `onBackground @ 10%` | `0dp` | Bottom nav, nav rail, top app bar |
| **Level 3 (Floating Overlays)** | `surfaceVariant` | `1dp` `onBackground @ 12%` | `4dp`–`6dp` ambient | Mini player/Cast bar, floating search, tooltips |
| **Level 4 (Modals & Sheets)** | `background` / `surfaceContainer` | `1dp` `onBackground @ 15%` | `8dp`–`12dp` | Dialogs, bottom sheets, source/track pickers |

### 5.2 Android TV Focus Treatment (10-Foot UI)

Every focusable element on TV (`isLayout(TV)` / `LocalFocusOutlineDefault.current == true`) uses a unified, unmistakable focus state:
- **Focus Border:** `2dp` solid `colorScheme.onBackground` (`#E9EAEE` / `#FFFFFF`) or `colorScheme.primary` when active/playing, replacing thin `1dp` borders (`Modifier.focusOutline()` / `TvFocus` animated `focus_outline`).
- **Focus Scale:**
  - Media cards (posters, episodes, hero CTAs): `scale = 1.06f` (`150ms` `FastOutSlowInEasing`), bringing `zIndex` to `1f` so the scaled card overlaps neighbors cleanly.
  - Buttons & chips: `scale = 1.03f` + `2dp` `onBackground` border + subtle background brighten (`onBackground @ 10%` overlay).
- **Focus Glow:** Optional subtle outer halo (`primary @ 25%` or `onBackground @ 18%`, `4dp` spread) on Hero/Player primary actions.

---

## 6. Component Tokens

### 6.1 Buttons

| Variant | Height (Phone / TV) | Horizontal Padding | Container Color | Content Color | Shape | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Primary CTA (`WhiteButton` / Play)** | `44dp` / `48dp` | `20dp` / `24dp` | `onBackground` (`#E9EAEE`) | `surfaceVariant` (`#111111`–`#2B2C30`) | Pill (`999dp`) or `10dp` | Highest visual priority (Play, Resume, Confirm) |
| **Accent CTA (Optional Brand)** | `44dp` / `48dp` | `20dp` / `24dp` | `primary` (`#3D50FA`) | `onPrimary` (`#FFFFFF`) | Pill (`999dp`) | Sync/Install/Primary highlight where brand emphasis is desired |
| **Secondary (`BlackButton` / Tonal)** | `44dp` / `48dp` | `16dp` / `20dp` | `surfaceVariant` (`#2B2C30`) | `onBackground` (`#E9EAEE`) | Pill (`999dp`) or `10dp` | Bookmark, Trailer, Download, Cancel |
| **Text / Ghost Button** | `40dp` / `44dp` | `12dp` / `16dp` | `Transparent` | `onBackground` or `primary` | `10dp` | "See All", tertiary dialog actions |
| **Icon Button (`WhiteIconButton`)** | `44dp` / `48dp` (`24dp` icon) | `10dp` | `Transparent` or `surfaceVariant @ 60%` | `onBackground` | `CircleShape` | Player OSD controls (`56dp` touch target in player), back/filter icons |

### 6.2 Cards

| Variant | Aspect Ratio | Width (Phone / TV) | Corner Radius | Metadata & Overlays |
| :--- | :--- | :--- | :--- | :--- |
| **Poster Card** | `2:3` | `110dp`–`128dp` (Phone) / `140dp`–`160dp` (TV) | `10dp` / `12dp` | Top-start: `SUB`/`DUB` micro-badge; Top-end: Rating/HD; Bottom: `3dp`–`4dp` progress bar (Continue Watching); Below: 1–2 line `titleSmall` |
| **Landscape / Episode Card** | `16:9` | `180dp`–`220dp` (Phone rail) / `260dp`–`300dp` (TV) / `100%` (Episode list) | `10dp` / `12dp` | Center/bottom-start play icon overlay; bottom `4dp` progress bar; Episode number (`labelMedium`) + title (`titleMedium`) + runtime (`bodySmall`) |
| **Info / Stat / Sync Card** | Flexible (`minHeight = 64dp`) | Full width / Grid | `12dp` | `surfaceContainer` fill + `1dp` `onBackground @ 8%` border; `12dp`–`16dp` internal padding |

### 6.3 Chips

- **Filter / Genre / Provider Chip (`WhiteFilterChip` / `ChipFilled`):**
  - **Height:** `32dp` (Phone) / `36dp` (TV), horizontal padding `12dp`, icon size `16dp`.
  - **Unselected:** `Transparent` or `surfaceContainer` fill, `1dp` border (`surfaceVariant`), `onSurfaceVariant` text.
  - **Selected:** `onBackground` fill (`#E9EAEE`), `background` text (`#111111`), `Transparent` border (or `primary @ 18%` fill + `primary` text/border for subtle filter bars).
  - **Focused (TV):** `2dp` `onBackground` border + leading check/highlight.

### 6.4 Top App Bar & Search Bar

- **Phone Top App Bar:** `56dp`–`64dp` height + `statusBars` inset; `surface` (`#1C1C20`) or `Transparent` over hero; `headlineLarge` / `titleLarge` title + trailing action icons (`44dp` touch targets).
- **TV / Tablet Header Bar:** `64dp` height + `27dp` top safe inset (TV); transparent over hero or `background`; hosts screen title, inline filter/provider pill, and clock (`TV`).
- **Search Bar:** `48dp` height (Phone) / `52dp` height (TV), `surfaceVariant` (`#2B2C30`) fill, `12dp` or `999dp` radius, leading search icon (`20dp`), trailing clear/voice icon (`44dp` target).

### 6.5 Bottom Navigation & Navigation Rail

- **Phone Bottom Navigation (`BottomNavigationView`):** `70dp` height (`@dimen/nav_view_height`) + `navigationBars` bottom inset; `surfaceVariant` (`#2B2C30` / `#000000` in AMOLED with `1dp` top hairline); 5 items (`Home`, `Search`, `Library`, `Downloads`, `Settings`); active pill indicator `primary @ 16%` (`64dp x 32dp`, `CircleShape`), active icon `primary` or `onBackground`, inactive icon `iconColor` (`#9BA0A6`).
- **Tablet / TV Navigation Rail (`NavigationRailView`):** `62dp`–`72dp` collapsed width (`@dimen/nav_rail_view_width`), `220dp` expanded width (TV); `surfaceVariant` background; `12dp` item spacing; `CustomIndicator` pill (`64dp x 36dp` / `CircleShape`); bottom-anchored account avatar (`nav_footer_profile_card`, `36dp` circular with `2dp` border) on TV/Emulator.

### 6.6 Progress Indicators

- **Linear Progress (Continue Watching / Episode / Update):** `3dp`–`4dp` track height, `999dp` cap radius; track `onBackground @ 18%`, active `primary` (or `#F53B66` / `onBackground` in player seekbar).
- **Player Seekbar:** `4dp` idle track -> `6dp`–`8dp` scrubbed/focused track; `14dp`–`16dp` circular thumb (visible on drag/focus); buffered segment `onBackground @ 35%`.
- **Circular / Download Progress (`PieFetchButton`):** Sizes `25dp` (continue watching), `35dp` (download header), `40dp` (episode), `45dp` (home poster); `2dp`–`3dp` stroke width; `primary` or `onBackground` active arc over `onBackground @ 20%` track.

### 6.7 Dialogs & Bottom Sheets

- **Dialogs (`AlertDialog`, `ActionDialog`, `SingleSelectDialog`, `LogcatDialog`):**
  - Container: `background` (`#111111` / `#000000`), `20dp` corner radius, `1dp` `onBackground @ 12%` border, `24dp` content padding.
  - Buttons: `WhiteButton` (confirm) + `BlackButton` (dismiss), `8dp` gap.
  - TV Max Width: `560dp` centered; Phone Max Width: `min(width - 32dp, 420dp)`.
- **Bottom Sheets (Phone Portrait) vs Side/Centered Modal (Landscape / TV):**
  - **Phone Portrait:** `ModalBottomSheet` with `24dp` top corner radius, `32dp x 4dp` drag handle (`onBackground @ 25%`), `surfaceContainer` / `background` fill, `navigationBars` bottom padding, max peek `512dp` or `85%` screen height.
  - **Landscape / TV:** Automatically adapts to a centered dialog (`520dp`–`640dp` max width, `20dp` radius) or right-side overlay drawer (`360dp`–`420dp` width) for source/subtitle/track selection (`player_select_source_and_subs.xml` pattern).
