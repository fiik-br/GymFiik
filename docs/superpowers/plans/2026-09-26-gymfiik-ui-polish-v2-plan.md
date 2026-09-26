# GymFiik UI Polish v2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Chart detail sheet, realistic body figure, friendlier ficha UI, animated aurora background and user-selectable accent color — all on branch `gymfiik-base` (worktree `.worktrees/gymfiik-base`).

**Architecture:** Kotlin + Compose + Room + MVVM, offline-first. New: accent color persisted in DataStore, delivered as `CompositionLocal`; animated background drawn behind the whole `NavHost`; chart details computed from the existing volume query extended with `sessionId` + exercise name.

**Tech Stack:** Compose Material3, Room, DataStore Preferences (new dependency), JUnit + kotlinx-coroutines-test.

## Global Constraints

- Portuguese UI copy (pt-BR), tone consistent with existing screens.
- Keep squared-panel visual language (no balloon cards), slim bottom bar untouched.
- All existing features keep working (fichas, sessões, fotos, métricas, histórico).
- Dark premium brand stays; the accent color is the only user-tunable value.
- Commit per task; run `./gradlew testDebugUnitTest assembleDebug` green before each commit.

---

### Task 1: Theming infrastructure — dynamic accent color

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/GymFiikColors.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/theme/Theme.kt` (wrap `MaterialTheme` with `CompositionLocalProvider`)
- Create: `app/src/main/java/com/gymfiik/app/repository/SettingsRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt` (AppContainer gains `settingsRepository`)
- Modify: `app/build.gradle.kts` (add `androidx.datastore:datastore-preferences`)
- Modify: `MainActivity.kt` (collect accent state, pass to `GymFiikTheme`)
- Test: `app/src/test/java/com/gymfiik/app/repository/SettingsRepositoryTest.kt`

**Interfaces:**
- Produces: `data class GymFiikPalette(val accent: Color)`; `val LocalAccentColor = compositionLocalOf { GymPrimary }`
- Produces: `SettingsRepository.accentArgb: Flow<Int>`, `suspend fun SettingsRepository.setAccentArgb(argb: Int)`
- Produces: `GymFiikTheme(accentColor: Color = GymPrimary, content: ...)`
- Later tasks consume `LocalAccentColor.current` instead of the constant `GymPrimary`.

- [x] **Step 1: failing test** — `accentOptionByArgb` resolves known presets and falls back to default:

```kotlin
class AccentOptionsTest {
    @Test fun `resolve returns cyan preset for default argb`() {
        assertEquals(AccentOptions.CYAN, AccentOptions.resolve(0xFF48C7FF.toInt()))
    }
    @Test fun `resolve falls back to cyan for unknown argb`() {
        assertEquals(AccentOptions.CYAN, AccentOptions.resolve(0xFF123456.toInt()))
    }
}
```

- [x] **Step 2: run, verify FAIL.**

- [x] **Step 3: implement**

`AccentOptions` in `GymFiikColors.kt` — 6 presets: Cyan `0xFF48C7FF` (padrão), Violet `0xFFB18CFF`, Green `0xFF5DFFBF`, Orange `0xFFFFB56B`, Pink `0xFFFF7AB8`, Blue `0xFF6AA8FF`. `LocalAccentColor` + `@Composable fun accentColor() = LocalAccentColor.current`.

`SettingsRepository(context)`: DataStore file `settings.pb`/`prefs`, `stringPreferencesKey("accent_argb")`, default = CYAN argb.

`GymFiikTheme(accentColor)`: `MaterialTheme(colorScheme.copy(primary = accentColor))` + `CompositionLocalProvider(LocalAccentColor provides accentColor)`. MainActivity: `accentArgb by container.settingsRepository.accentArgb.collectAsStateWithLifecycle(initial)`.

- [x] **Step 4: run tests → PASS.**

- [x] **Step 5: migrate direct `GymPrimary` usages to `LocalAccentColor.current`** — 41 refs across 10 files: `BodyMapFigure`, `VolumeBarChart`, `GymFiikBottomBar`, `GymFiikPrimaryButton`/cards helpers, `BodyMetricsScreen`, `HomeScreen`, `ProfileTabScreen`, etc. Mechanical: at composable entry `val accent = LocalAccentColor.current`, pass down. In `BodyMapFigure`/`VolumeBarChart` native `Paint` calls, replace hardcoded ARGB int with `accent.toArgb()`.

- [x] **Step 6: full test + build green, commit** `feat: dynamic accent color infrastructure`.

---

### Task 2: Animated aurora background

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/components/AuroraBackground.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt` (Box root: aurora behind NavHost; Scaffold `containerColor = Color.Transparent`)
- Modify: `app/src/main/java/com/gymfiik/app/MainActivity.kt` if root Surface currently paints background.

**Interfaces:**
- Produces: `@Composable fun AuroraBackground(modifier: Modifier = Modifier)` — draws base vertical gradient (`GymBackgroundTop→Bottom`) + 3 radial blobs tinted with `LocalAccentColor` (alpha 0.10–0.18), centers animated by `rememberInfiniteTransition` (`animateFloat`, durations 9s/13s/17s, `RepeatMode.Reverse`).

- [x] **Step 1:** implement `AuroraBackground` — Canvas: blob 1 top-left drifting right, blob 2 bottom-right drifting up, blob 3 mid drifting diagonally; each `Brush.radialGradient(listOf(accent.copy(alpha), Color.Transparent), center, radius)`.
- [x] **Step 2:** mount behind content; set scaffold/content surfaces transparent where they currently paint `background` — verify panels still have their own glass surface.
- [x] **Step 3:** build, install on device, screenshot the 3 tabs; confirm motion by two screenshots 2s apart (blobs shifted) on Treinos.
- [x] **Step 4:** commit `feat: animated aurora background tied to accent color`.

---

### Task 3: Gear mini block + color picker; smaller mini blocks

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileTabScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/AccentPickerSheet.kt`

**Interfaces:**
- Consumes: `AccentOptions` (Task 1), `SettingsRepository` (Task 1) via `ProfileViewModel` (add `settingsRepository` param + `fun setAccent(argb: Int)`; expose `currentAccentArgb: StateFlow<Int>`).
- Produces: `@Composable fun AccentPickerSheet(currentArgb: Int, onPick: (Int) -> Unit)`.

- [x] **Step 1:** ProfileTabScreen mini blocks: padding 14→10.dp, value typography `titleLarge→titleMedium`, Row gets 3 blocks — add `Cor do app` block with drawn gear (Canvas: circle + 8 teeth via rotated rects) opening `ModalBottomSheet`.
- [x] **Step 2:** sheet lists 6 `AccentOptions` as row: accent-filled swatch circle + name + check on selected; tap → `viewModel.setAccent`, dismiss. Immediate visual change (aurora + buttons recolor).
- [x] **Step 3:** build + device check: pick violet → bottom bar dot, buttons, chart, aurora all change; relaunch keeps the choice (DataStore persisted).
- [x] **Step 4:** commit `feat: accent color picker in Mini blocos gear`.

---

### Task 4: Chart detail sheet (tap → full details)

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutSessionDao.kt` — extend `SessionVolumeRow` with `sessionId`, `exerciseName` (join `exercises`)
- Modify: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutSession.kt` — `SessionVolumePoint(sessionId, startedAt, exerciseName, weightKg, reps)`
- Modify: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt` (mapping)
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileViewModel.kt` — `data class PeriodDetail(...)`, `internal fun computePeriodDetail(points, sessions, templates?, period, now)`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ChartDetailsSheet.kt`
- Modify: `ProfileTabScreen.kt` — chart panel clickable → show sheet
- Test: extend `ProfileViewModelTest.kt`

**Interfaces:**
- `computePeriodDetail` produces: `totalVolumeKg`, `sessionCount`, `avgSessionMinutes`, `bestBucket: ChartBucket?`, `topExercises: List<Pair<String, Double>>` (top 5 by volume), `sessionsDetail: List<SessionDetailLine(title, date, durationLabel, volumeKg)>`.
- Sheet UI: resumo em 2×2 stats + barra destacando melhor período + lista de sessões do período + top exercícios.

- [x] **Step 1: failing tests** — detail math: session grouping, avg duration, top exercise ordering.
- [x] **Step 2: FAIL → implement query/mapper/computation → PASS.**
- [x] **Step 3:** UI sheet + chart panel `Modifier.clickable` (indication) — copy: título "Detalhes — Semana" (período ativo).
- [x] **Step 4:** build, device: tap chart → sheet com dados reais; each period recalculates.
- [x] **Step 5:** commit `feat: chart details sheet for treinos e cargas`.

---

### Task 5: Realistic body figure v2

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/components/BodyMapFigure.kt`

- [x] **Step 1:** redraw silhouette with `Path` + `cubicTo`: head oval with jaw, trapezius sloping to rounded shoulders, deltoid caps, pec curve → tapered waist, hip flare; arms two-segment (upper taper + forearm) with elbow bend slightly outward, hands as small circles; legs: quad taper to knee, calf belly curve, ankle, foot wedge. Single closed outline path + subtle `GymSurface` fill + 1.2u accent-tinted stroke; soft inner shading line for torso center.
- [x] **Step 2:** re-anchor callouts on new geometry: peito (direita, y≈30u), cintura (esquerda, 47u), quadril (direita, 54u), braços nos bíceps (33u), coxas (64u) — same 7 callouts, no crossings.
- [x] **Step 3:** device screenshot Métricas; iterate proportions until the figure reads human at a glance (up to 3 passes).
- [x] **Step 4:** commit `refine: realistic body figure for metricas`.

---

### Task 6: Ficha internal UI polish (list + editor)

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateFormScreen.kt`

- [x] **Step 1:** list: ficha rows inside one squared panel w/ dividers (consistent with Treinos tab), row = name + exercise count + updated date; actions: Iniciar / Editar / Arquivar as compact text actions (same behavior, current callbacks kept).
- [x] **Step 2:** editor: squared sections "Informações" (nome/notas) and "Exercícios"; each exercise row shows alvo chips "3×10–12 · 60s" in accent, add-exercise button full-width outline; field errors under fields as today.
- [x] **Step 3:** build, device walkthrough: open list, open a ficha, check sections/readability.
- [x] **Step 4:** commit `refine: ficha list and editor layout polish`.

---

### Task 7: Final verification

- [ ] **Step 1:** `./gradlew testDebugUnitTest assembleDebug` green; all prior tests pass.
- [ ] **Step 2:** install; screenshot Treinos/Métricas/Eu (aurora visible), chart sheet open, color picked (non-default), body figure, ficha screens.
- [ ] **Step 3:** update `AGENTS.md` if structure/conventions changed (DataStore settings, accent local, AuroraBackground).

---

## Self-review notes

- All 5 user asks map to tasks: chart details (T4), realistic figure (T5), ficha UI (T6), aurora background (T2), gear/picker + smaller mini blocks (T3); theme infra (T1) unblocks T2/T3.
- Spec gaps none; T2/T3/T4 depend on T1 ordering.
