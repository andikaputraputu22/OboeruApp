# Oboeru UI Design Guidelines & Visual Cohesion Reference

> **Purpose**: This document defines the visual language, component standards, and UI craft rules for **OboeruApp** (Android & iOS, Compose Multiplatform). Every new screen, bottom sheet, and polish pass should follow these rules so the product stays calm, consistent, and human-crafted.

---

## 1. Aesthetic North Star

Oboeru's visual identity is **calm Japanese editorial minimalism** — spacious typography, quiet solid surfaces, restrained semantic color, and effortless scanning in both **Dark** and **Light** modes.

Reference screens that embody the target standard:
- **Landing Screen** (`features/onboarding/ui/LandingScreen.kt`): iconic Kanji mark (`覚`), generous whitespace, crisp monochromatic CTAs.
- **Profile Screen** (`features/profile/ui/ProfileScreen.kt`): grouped `surface` cards, subtle `1.dp` hairline borders, `colors.divider` separators, zero visual noise.
- **Statistics Tab** (`features/myjapanese/ui/components/StatisticsTabContent.kt`): clean analytical cards, clear typographic hierarchy, focused accent usage.

---

## 2. Core Craft Rules (Do / Don't)

| Area | Do | Don't |
| --- | --- | --- |
| **Card Surfaces** | Use solid `MaterialTheme.colorScheme.surface` with `1.dp` `OboeruTheme.colors.cardBorder`. | Don't add `Brush.horizontalGradient` / `Brush.verticalGradient` backgrounds or colored `accent.copy(...)` borders to standard hero/summary/list cards. |
| **Card Labels** | Use calm sentence-case labels inside cards (e.g. `"Today's progress"`, `"JLPT N5 mastery"`, `"JLPT N5 · Vocabulary"`). | Don't put shouty ALL-CAPS tracked eyebrows (`"TODAY'S PROGRESS"`, `"N5 MASTERY"`, `"MASTERED"`) inside every card. Reserve ALL-CAPS (`11.sp`, `letterSpacing = 1.sp`) strictly for top-level list section headers (`STUDY BLOCKS`, `STUDY MODULES`). |
| **Metrics & Percentages** | Render primary stats directly as crisp bold typography (e.g. `18.sp` bold `"75%"`). | Don't wrap percentages or short status labels in extra outlined `CircleShape` pills. |
| **Metadata Density** | Combine secondary metadata into a single quiet dot-separated line (e.g. `"Daily Life · 2 min · 3 questions"`). | Don't stack multiple category pills, icon-chips, and redundant item counts inside compact cards. |
| **Nested Actions** | Separate secondary actions inside a card with a `1.dp` `OboeruTheme.colors.divider` and a clean inline row (e.g. `Today's review` inside mastery cards). | Don't nest a bordered colored rounded box inside another card (*box-inside-box*). |
| **Icons & Symbols** | Use vector drawables (`Res.drawable.*`) and clean text labels. | Don't use raw emojis (`🔥`, `🎉`) or inline Unicode prefixes (`"✓ Correct!"`, `"✓ Mark as Mastered"`, `"✓ Added"`) in UI chrome. |
| **Filters & Switchers** | Use `OboeruSegmentedSwitcher` or a single unified `CircleShape` pill rail (`colors.switcherActivePill`). | Don't render separate bordered filter pills with distinct colored outlines per screen. |
| **Interactive Integrity** | Every visible button or icon must perform a real action. | Don't leave no-op `{}` buttons (such as an unwired notification bell) visible in production screens. |

---

## 3. Color & Token System

All theme tokens live in `shared/src/commonMain/kotlin/com/acs/oboeruapp/core/designsystem/theme/Theme.kt` via `OboeruTheme.colors` (`OboeruExtendedColors`). Never hardcode `Color(0x...)` inside feature UI files.

### Surfaces & Borders
- **Card background**: `MaterialTheme.colorScheme.surface`
- **Card border**: `OboeruTheme.colors.cardBorder` (`1.dp`)
- **Card divider**: `OboeruTheme.colors.divider` (`1.dp`)
- **Subtle muted fill**: `OboeruTheme.colors.subtleFill`
- **Progress track**: `OboeruTheme.colors.progressTrack`
- **Active segmented pill**: `OboeruTheme.colors.switcherActivePill`

### Semantic Module Accents
Use accent colors **sparingly** — primarily for circular icon containers (`accent.copy(alpha = 0.14f–0.15f)`), progress fills, and key inline status text:
- **Vocabulary**: `colors.sky`
- **Kanji**: `colors.violet`
- **Grammar / Completed / Passed**: `colors.emerald`
- **Reading · Dokkai / Caution**: `colors.amber`
- **Today's Review / Streak**: `colors.orange`
- **Error / Low Timer**: `colors.softRed` / `MaterialTheme.colorScheme.error`
- **Furigana Reading**: `colors.furigana` (Warm Orange: `#FB923C` dark / `#EA580C` light) — rendered as true inline interlinear ruby directly above Kanji runs via `FuriganaWordText`, `FuriganaSentenceText`, and `FuriganaClozeSentenceText` (`FuriganaReadingAligner` + bottom-aligned `FlowRow`).

### Primary & Secondary CTAs
- **Primary Pill CTA**: `CircleShape`, `height(52.dp)`, `colors.ctaBackground` fill, `colors.ctaContent` text (high-contrast monochrome black/white depending on theme).
- **Secondary Pill CTA**: `CircleShape`, `height(48.dp)`, `MaterialTheme.colorScheme.surface` fill, `1.dp` `colors.cardBorderStrong` border.

---

## 4. Standardized Component Patterns

### 4.1 Card Radii & Progress Bars
- **Standard list/grid cards**: `RoundedCornerShape(20.dp)` to `RoundedCornerShape(22.dp)`
- **Hero / modal summary cards**: `RoundedCornerShape(22.dp)` to `RoundedCornerShape(24.dp)`
- **Progress bars**: `4.dp` height, `CircleShape`, `colors.progressTrack` background, animated fill width.

### 4.2 Leading Icon Badges
- **Shape**: Borderless `CircleShape` (`40.dp`–`46.dp` for list/hub cards, `54.dp`–`56.dp` for summary heroes).
- **Fill**: `accent.copy(alpha = 0.14f)` with `accent` tinted vector icon (`19.dp`–`26.dp`). No outer border.

### 4.3 Segmented Controls & Filter Bars
- Use `OboeruSegmentedSwitcher` (`core/designsystem/components/OboeruSegmentedSwitcher.kt`) with `containerColor = MaterialTheme.colorScheme.surface` for 2–3 option switchers:
  - My Japanese tab switch (`Curriculum` / `Statistics`)
  - Kana Character Table category switch (`Basic` / `Dakuten` / `Yoon`)
  - Module switcher (`Vocab` / `Kanji` / `Grammar`)
  - Unit detail filters (`All` / `To Learn` / `Mastered`)
  - JLPT Flashcard filters (`All` / `To Learn` / `Due` across Vocab, Kanji, and Grammar)
  - Reading list filters (`All` / `Unread` / `Completed`)
  - Mock test mode (`Timed · 15 min` / `Untimed`) & review filter (`All` / `Missed`)
- Use the matching compact unified pill rail (`height(40.dp)`, `padding(3.dp)`, `colors.switcherActivePill`) for 4+ option strips:
  - Curriculum level selector (`Kana | N5 | N4 | N3 | N2 | N1`)
  - Kana Quiz & Kana Flashcard category filters (`All | Basic | Dakuten | Yoon`)

### 4.4 Bottom Sheets
- Include a consistent fixed top header with title/context and a circular close button (`SheetIconCircleButton` + `Res.drawable.ic_close`).
- Keep primary action buttons clean without inline Unicode prefixes.

---

## 5. Compose Multiplatform & KMP UI Rules

- **`ModifierParameter` Lint**: Every `@Composable` accepting a `Modifier` **must** declare `modifier: Modifier = Modifier` as its **first optional parameter**.
- **Pure KMP `commonMain`**: Never import `android.*`, `java.*`, `javax.*`, or `platform.*` inside `commonMain`. Use `TimeProvider` (`kotlinx.datetime`), `OboeruTheme.colors`, and Compose Multiplatform `Res.drawable.*`.
- **Null Safety**: Avoid `!!` in UI and ViewModel code.
- **Stable APIs**: `FlowRow` is stable in Compose `1.12.0` — do not add redundant `@OptIn(ExperimentalLayoutApi::class)`.
- **Furigana Helper**: Always pass all 3 parameters to `shouldDisplayFurigana(word, reading, showFurigana)`. For **JLPT N4–N1** content packs (v1.1+), use pre-annotated per-word ruby markup (e.g., `毎日[まいにち]六時[ろくじ]半[はん]`) parsed into `List<RubySegment>` by `FuriganaReadingAligner` so multi-Kanji compounds display per-word furigana without on-device morphological dictionaries or UI changes.

---

## 6. UI Cohesion Pass Changelog (v1.0.0)

Summary of the visual cohesion refactor applied prior to v1.0.0 release readiness (`31 Kotlin files` + `1 unit test` + docs, removing over `400` net lines of boilerplate chrome):

1. **Home (`HomeScreen`, `UserHeader`, `DailySummaryBanner`, `TimeProvider`, `HomeViewModel`)**
   - Replaced hardcoded `"Konbanwa,"` with local-time-aware Japanese greeting (`Ohayou,` / `Konnichiwa,` / `Konbanwa,`), covered by `TimeGreetingTest`.
   - Removed the unwired no-op notification bell button from `UserHeader`.
   - Flattened `DailySummaryBanner` to solid `surface` + `cardBorder`, sentence-case heading, and vector `ic_star` streak badge (replacing raw `"🔥"` emoji + bordered pill).
2. **My Japanese Hub (`CurriculumTabContent`, `JlptHubContent`)**
   - Unified `CurriculumLevelSelector` into a single seamless pill rail without 6 separate borders.
   - Flattened `OverallKanaMasteryBanner` and `OverallJlptMasteryBanner` to solid `surface` cards with typographic `%` display and a hairline-separated inline `Today's review` action row (removing nested orange bordered box).
   - Aligned `N5MiniMockTestCard` with `JlptModuleCatalogCard`'s calm solid-surface styling.
3. **Kana Chart, Kana Practice, Unit Grids & Reading List (`KanaChartScreen`, `KanaQuizScreen`, `KanaFlashcardScreen`, `JlptModuleUnitsScreen`, `ReadingUnitsScreen`)**
   - Unified `KanaChartScreen` category switcher (`Basic`, `Dakuten`, `Yoon`) onto `OboeruSegmentedSwitcher` and flattened `KanaMasteryBanner` to solid `surface` + `cardBorder`.
   - Unified `KanaQuizScreen` and `KanaFlashcardScreen` 4-option filters (`All | Basic | Dakuten | Yoon`) onto the compact unified pill rail matching `CurriculumLevelSelector`.
   - Simplified `JlptUnitCard` by removing redundant `"N items"` and micro-caps `"MASTERED"` labels.
   - Flattened `MatomeCheckpointCard` to a concise 2-line solid card matching the unit grid.
   - Replaced bordered amber filter pills in `ReadingUnitsScreen` with `OboeruSegmentedSwitcher`, flattened `ReadingProgressBanner`, simplified `ReadingUnitHeader`, and elevated the Japanese title above a single quiet metadata line in `ReadingPassageRowCard`.
4. **Unit Details, JLPT Flashcards, Reading Reader, Matome & Mock Test**
   - Flattened hero and summary cards across `VocabUnitDetailScreen`, `KanjiUnitDetailScreen`, `GrammarUnitDetailScreen`, `ReadingPassageScreen`, `MatomeSessionScreen`, and `N5MockTestScreen` to solid `surface` + `cardBorder`.
   - Standardized Vocab, Kanji, and Grammar unit detail filter bars, JLPT Flashcard filter bars (`All` / `To Learn` / `Due`), and `N5MockTestScreen` Review Answers filter (`All` / `Missed`) onto `OboeruSegmentedSwitcher`.
   - Cleaned up raw `"✓ "` text prefixes across detail bottom sheets, `AddBlockBottomSheet`, Kana/JLPT quiz feedback banners, and Kana free-practice counters, and removed redundant `@OptIn(ExperimentalLayoutApi::class)` annotations in `KanjiDetailBottomSheet`.
