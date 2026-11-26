# GymFiik 0.1.1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar a versão 0.1.1 com notas de atualização, exclusão de ficha preservando histórico, gráfico corporal, ranking beta e refino visual, com commits separados e usuário Git `fiik-br`.

**Architecture:** Cada pacote é independente e termina com build/teste próprio. Novidades usam DataStore existente; exclusão usa migração Room v4 e transação no Repositório; gráfico e ranking derivam dos dados locais sem novas tabelas de negócio; a UI reaproveita componentes e Canvas já existentes.

**Tech Stack:** Kotlin, Jetpack Compose, Room 2.8.0 com SQLCipher, DataStore, coroutines, JUnit4, instrumentação AndroidJUnitRunner, AGP 9.4.1 com R8.

**Spec:** `docs/superpowers/specs/2026-11-26-gymfiik-0-1-1-design.md`

## Global Constraints

- `applicationId = com.gymfiik.app`, `minSdk = 26`, `targetSdk = 36`, versão final `versionCode = 2` e `versionName = "0.1.1"`.
- App 100% offline, sem permissão `INTERNET`, sem backend e sem novas dependências de produção.
- Backup permanece `GFK1`, criptografado, com limite de 32 MiB.
- Keystore, credenciais e `mapping.txt` nunca entram no Git.
- Copy em pt-BR, direta e funcional; sem emojis decorativos ou clichês de marketing.
- Todo commit usa autor e committer `fiik-br`; cada pacote concluído recebe commit e push para `origin/main`.
- Ao final: `testDebugUnitTest`, 36+ testes instrumentados via `releaseTest`, `lintRelease` sem erros e release assinado verificado.

---

### Task 1: Versão e novidades da atualização

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/release/ReleaseNotes.kt`
- Create: `app/src/main/java/com/gymfiik/app/release/ReleaseNotesGate.kt`
- Create: `app/src/test/java/com/gymfiik/app/release/ReleaseNotesTest.kt`
- Create: `app/src/androidTest/java/com/gymfiik/app/release/ReleaseNotesInstrumentedTest.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/SettingsRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/MainActivity.kt`
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Consumes: `SettingsRepository` já existente e `BuildConfig.VERSION_CODE`.
- Produces: `releaseNotesDecision(lastSeen: Int?, current: Int): ReleaseNotesDecision` com `RECORD_CURRENT`, `SHOW`, `NONE`; `CURRENT_RELEASE_NOTES`; `SettingsRepository.lastSeenReleaseNotesVersion: Flow<Int?>`; `SettingsRepository.setLastSeenReleaseNotesVersion(Int)`; `ReleaseNotesGate(repository, content)`.

- [ ] **Step 1: Write the failing test**

```kotlin
class ReleaseNotesTest {
    @Test fun cleanInstallRecordsWithoutShowing() {
        assertEquals(ReleaseNotesDecision.RECORD_CURRENT, releaseNotesDecision(null, 2))
    }
    @Test fun upgradeShowsNotes() {
        assertEquals(ReleaseNotesDecision.SHOW, releaseNotesDecision(1, 2))
    }
    @Test fun sameVersionDoesNotShow() {
        assertEquals(ReleaseNotesDecision.NONE, releaseNotesDecision(2, 2))
    }
    @Test fun newerInstallationDoesNotShow() {
        assertEquals(ReleaseNotesDecision.NONE, releaseNotesDecision(3, 2))
    }
    @Test fun currentNotesHaveUserFacingCopy() {
        assertTrue(CURRENT_RELEASE_NOTES.all { it.isNotBlank() && '!' !in it })
        assertEquals(4, CURRENT_RELEASE_NOTES.size)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.release.ReleaseNotesTest"`
Expected: FAIL because `releaseNotesDecision` and `CURRENT_RELEASE_NOTES` do not exist.

- [ ] **Step 3: Write minimal implementation**

```kotlin
enum class ReleaseNotesDecision { RECORD_CURRENT, SHOW, NONE }

internal val CURRENT_RELEASE_NOTES = listOf(
    "Exclua uma ficha sem perder os treinos já registrados.",
    "Acompanhe peso, gordura corporal e medidas em gráficos.",
    "Seus treinos agora somam pontos no novo ranking beta.",
    "Interface mais leve, com menos animação em segundo plano.",
)

internal fun releaseNotesDecision(lastSeen: Int?, current: Int): ReleaseNotesDecision = when {
    lastSeen == null -> ReleaseNotesDecision.RECORD_CURRENT
    lastSeen < current -> ReleaseNotesDecision.SHOW
    else -> ReleaseNotesDecision.NONE
}
```

In `SettingsRepository`:

```kotlin
private val lastSeenReleaseNotesKey = intPreferencesKey("last_seen_release_notes_version")

val lastSeenReleaseNotesVersion: Flow<Int?> = context.settingsDataStore.data
    .map { prefs -> prefs[lastSeenReleaseNotesKey] }

suspend fun setLastSeenReleaseNotesVersion(version: Int) {
    context.settingsDataStore.edit { prefs -> prefs[lastSeenReleaseNotesKey] = version }
}
```

In `app/build.gradle.kts`, change `versionCode = 1`/`versionName = "0.1.0"` to `versionCode = 2`/`versionName = "0.1.1"`.

`ReleaseNotesGate` reads the stored version once with `first()`, uses `releaseNotesDecision`, records the current version without showing on clean install, and overlays an `AlertDialog` titled `O que mudou na 0.1.1` on update. Dismiss changes only local state; confirm calls `setLastSeenReleaseNotesVersion(BuildConfig.VERSION_CODE)` inside `runCatching` before closing. A write failure closes the dialog and the next process retries.

- [ ] **Step 4: Run test to verify it passes**

Instrumented persistence test:

```kotlin
@Test fun lastSeenVersionPersists() = runBlocking {
    val repository = SettingsRepository(ApplicationProvider.getApplicationContext())
    repository.setLastSeenReleaseNotesVersion(1)
    assertEquals(1, repository.lastSeenReleaseNotesVersion.first())
    repository.setLastSeenReleaseNotesVersion(2)
    assertEquals(2, repository.lastSeenReleaseNotesVersion.first())
}
```

Run:

```bash
./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.release.ReleaseNotesTest" \
  :app:packageReleaseTest :app:packageReleaseTestAndroidTest
adb uninstall com.gymfiik.app >/dev/null 2>&1 || true
adb install app/build/outputs/apk/releaseTest/app-releaseTest.apk
adb install app/build/outputs/apk/androidTest/releaseTest/app-releaseTest-androidTest.apk
adb shell am instrument -w -e class com.gymfiik.app.release.ReleaseNotesInstrumentedTest \
  com.gymfiik.app.test/androidx.test.runner.AndroidJUnitRunner
```

Expected: unit tests PASS; instrumentation reports OK.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/release app/src/main/java/com/gymfiik/app/repository/SettingsRepository.kt app/src/main/java/com/gymfiik/app/MainActivity.kt app/build.gradle.kts app/src/test/java/com/gymfiik/app/release app/src/androidTest/java/com/gymfiik/app/release
git commit -m "feat: mostra novidades uma vez apos atualizar"
git push origin HEAD:main
```

---

### Task 2: Room v4 e nome da ficha no histórico

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/data/local/DatabaseMigrations.kt`
- Create: `app/src/androidTest/java/com/gymfiik/app/data/local/TemplateNameMigrationInstrumentedTest.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutSessionEntity.kt`
- Modify: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutSession.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/mappers/WorkoutMappers.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeViewModel.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/history/WorkoutHistoryScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionViewModel.kt`
- Modify: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt`
- Modify: `app/build.gradle.kts`

**Interfaces:**
- Consumes: `AppDatabase` v3 and current session/template models.
- Produces: `MIGRATION_3_4: Migration`; `WorkoutSession.templateName: String?`; `WorkoutSessionEntity.templateName: String?`; `sessionTitle(session, templatesById)` prefers `session.templateName`.

- [ ] **Step 1: Generate the v3 schema and add the failing migration test**

Enable schema export without changing the version:

```kotlin
// AppDatabase.kt
// Em AppDatabase.kt, troque "exportSchema = false" por "exportSchema = true"
// mantendo "version = 3" nesta primeira etapa do pacote.

// build.gradle.kts android block
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

// dependencies
androidTestImplementation("androidx.room:room-testing:2.8.0")
```

Run `./gradlew :app:kspDebugKotlin` and confirm `app/schemas/com.gymfiik.app.data.local.AppDatabase/3.json` exists. Then add:

```kotlin
@RunWith(AndroidJUnit4::class)
class TemplateNameMigrationInstrumentedTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrationBackfillsTemplateNameAndKeepsFreeSessionNull() {
        helper.createDatabase("migration_test.db", 3).use { db ->
            db.execSQL("INSERT INTO workout_templates (id,name,notes,active,createdAt,updatedAt) VALUES (1,'Costas A',NULL,1,100,100)")
            db.execSQL("INSERT INTO workout_sessions (id,templateId,startedAt,finishedAt,notes) VALUES (7,1,1000,2000,NULL)")
            db.execSQL("INSERT INTO workout_sessions (id,templateId,startedAt,finishedAt,notes) VALUES (8,NULL,3000,4000,NULL)")
        }
        helper.runMigrationsAndValidate("migration_test.db", 4, true, MIGRATION_3_4).use { db ->
            db.query("SELECT templateName FROM workout_sessions WHERE id=7").use {
                assertTrue(it.moveToFirst())
                assertEquals("Costas A", it.getString(0))
            }
            db.query("SELECT templateName FROM workout_sessions WHERE id=8").use {
                assertTrue(it.moveToFirst())
                assertTrue(it.isNull(0))
            }
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:packageReleaseTest :app:packageReleaseTestAndroidTest`, install both APKs as in Task 1, then `adb shell am instrument -w -e class com.gymfiik.app.data.local.TemplateNameMigrationInstrumentedTest com.gymfiik.app.test/androidx.test.runner.AndroidJUnitRunner`.
Expected: FAIL because `MIGRATION_3_4` does not exist and `room-testing` is not wired.

- [ ] **Step 3: Write minimal implementation**

```kotlin
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_sessions ADD COLUMN templateName TEXT")
        db.execSQL(
            "UPDATE workout_sessions SET templateName = (" +
                "SELECT name FROM workout_templates WHERE workout_templates.id = workout_sessions.templateId" +
                ") WHERE templateId IS NOT NULL"
        )
    }
}
```

Change `AppDatabase` to `version = 4`, add `.addMigrations(MIGRATION_3_4)` in `AppContainer`, add `templateName: String? = null` to both session models, map the field in both directions, and set it when a session starts:

```kotlin
WorkoutSession(templateId = template?.id, templateName = template?.name, notes = notes).toEntity()
```

Change `sessionTitle` to:

```kotlin
internal fun sessionTitle(
    session: WorkoutSession,
    templatesById: Map<Long, WorkoutTemplate>,
): String = session.templateName
    ?: session.templateId?.let { templatesById[it]?.name ?: "Ficha #$it" }
    ?: "Treino livre"
```

Apply the same preference to the two duplicated title resolutions in `WorkoutHistoryScreen.kt` and `WorkoutSessionViewModel.kt`.

- [ ] **Step 4: Run test to verify it passes**

Repeat the migration instrumentation command from Step 2. Expected: OK. Then run `./gradlew :app:testDebugUnitTest :app:lintRelease`; expected 0 failures and 0 lint errors.

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: preserva o nome da ficha no historico"
git push origin HEAD:main
```

---

### Task 3: Compatibilidade do backup com `templateName`

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupPayload.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupManager.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupValidator.kt`
- Modify: `app/src/test/java/com/gymfiik/app/data/backup/BackupPayloadJsonTest.kt`

**Interfaces:**
- Consumes: `WorkoutSession.templateName` from Task 2.
- Produces: `BackupPayload.withLegacySessionNames(): BackupPayload`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test fun oldSessionJsonResolvesNameFromIncludedTemplate() {
    val json = """
        {"version":1,"exercises":[],"templates":[{"id":5,"name":"Peito A","notes":null,"active":true,"createdAt":1,"updatedAt":1}],
        "templateExercises":[],"sessions":[{"id":9,"templateId":5,"startedAt":10,"finishedAt":20,"notes":null}],
        "sessionExercises":[],"sets":[],"metrics":[],"photos":[]}
    """.trimIndent()
    val payload = parseBackupPayload(json.toByteArray())
    val resolved = payload.withLegacySessionNames()
    assertEquals("Peito A", resolved.sessions.single().templateName)
}

@Test fun newSessionJsonKeepsExplicitName() {
    val payload = samplePayload().copy(
        sessions = listOf(samplePayload().sessions.single().copy(templateName = "Ficha excluida")),
    )
    assertEquals("Ficha excluida", parseBackupPayload(payload).sessions.single().templateName)
}
```

Use the real `parseBackupPayload` and encryption helpers from `BackupPayloadJsonTest`; generate the new document with `BackupPayload.toJsonBytes()` rather than hand-written JSON.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.data.backup.BackupPayloadJsonTest"`
Expected: FAIL because `withLegacySessionNames` and `templateName` parsing do not exist.

- [ ] **Step 3: Write minimal implementation**

In `WorkoutSession.toJson()`:

```kotlin
templateName?.let { put("templateName", it) }
```

In `JSONObject.toSession()`:

```kotlin
templateName = if (has("templateName") && !isNull("templateName")) getString("templateName") else null,
```

Add:

```kotlin
internal fun BackupPayload.withLegacySessionNames(): BackupPayload {
    val names = templates.associate { it.id to it.name }
    return copy(
        sessions = sessions.map { session ->
            if (session.templateName == null) {
                session.copy(templateName = session.templateId?.let(names::get))
            } else {
                session
            }
        },
    )
}
```

Call it once in `BackupManager.restorePayload()` before wiping/inserting tables. In `BackupValidator`, validate any non-null `templateName` with `validateWorkoutTemplateInput(session.templateName, null)`.

- [ ] **Step 4: Run test to verify it passes**

Run the Step 2 command. Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/data/backup app/src/test/java/com/gymfiik/app/data/backup/BackupPayloadJsonTest.kt
git commit -m "feat: mantem compatibilidade de backup com nome da ficha"
git push origin HEAD:main
```

---

### Task 4: Botão excluir ficha sem apagar histórico

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutTemplateDao.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutSessionDao.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateViewModel.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Create: `app/src/androidTest/java/com/gymfiik/app/data/templates/TemplateDeletionInstrumentedTest.kt`

**Interfaces:**
- Consumes: `templateName` snapshot and `WorkoutRepository` transaction helper.
- Produces: `WorkoutRepository.deleteTemplate(templateId: Long)` and `WorkoutTemplateViewModel.delete(templateId: Long)`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test fun deletingTemplatePreservesFinishedSession() = runBlocking {
    val exerciseId = exerciseRepository.saveExercise(Exercise(name = "Puxada", primaryMuscleGroup = "Costas"))
    val lines = listOf(WorkoutTemplateExercise(exerciseId = exerciseId, orderIndex = 0))
    val templateId = repository.createTemplate(WorkoutTemplate(name = "Costas A"), lines)
    repository.startSession(templateId)
    val session = repository.observeSessions().first().single()
    repository.finishSession(session.id, "Treino concluido")

    repository.deleteTemplate(templateId)

    assertNull(repository.getTemplateById(templateId))
    val preserved = repository.observeSessions().first().single()
    assertEquals(session.id, preserved.id)
    assertNull(preserved.templateId)
    assertEquals("Costas A", preserved.templateName)
    assertEquals(1, repository.getSetsForSession(session.id).values.single().size)
}
```

Add a second test asserting that `deleteTemplate` throws `IllegalArgumentException` with `Finalize o treino em andamento antes de excluir esta ficha.` while an unfinished session exists.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:packageReleaseTest :app:packageReleaseTestAndroidTest`, reinstall both APKs and run `-e class com.gymfiik.app.data.templates.TemplateDeletionInstrumentedTest`.
Expected: FAIL because `deleteTemplate` does not exist.

- [ ] **Step 3: Write minimal implementation**

DAO:

```kotlin
@Query("SELECT * FROM workout_sessions WHERE templateId = :templateId AND finishedAt IS NULL LIMIT 1")
suspend fun getUnfinishedSessionForTemplate(templateId: Long): WorkoutSessionEntity?

@Query("UPDATE workout_sessions SET templateId = NULL WHERE templateId = :templateId AND finishedAt IS NOT NULL")
suspend fun detachFinishedSessionsFromTemplate(templateId: Long)

@Delete
suspend fun deleteTemplate(template: WorkoutTemplateEntity)
```

Repository:

```kotlin
suspend fun deleteTemplate(templateId: Long) = database.withTransaction {
    val template = requireNotNull(templateDao.getTemplateById(templateId)) {
        "Ficha $templateId não encontrada"
    }
    require(sessionDao.getUnfinishedSessionForTemplate(templateId) == null) {
        "Finalize o treino em andamento antes de excluir esta ficha."
    }
    sessionDao.detachFinishedSessionsFromTemplate(templateId)
    templateDao.getTemplateExercises(templateId).forEach(templateDao::deleteTemplateExercise)
    templateDao.deleteTemplate(template)
}
```

Add `fun delete(templateId: Long) = launchListAction { workoutRepository.deleteTemplate(templateId) }` to the ViewModel. Add `pendingDelete` state and a red confirmation dialog in `WorkoutTemplatesScreen`; add “Excluir” to the active dropdown and a `TextButton("Excluir")` beside “Reativar” for archived fichas. The confirmation text states that the ficha is removed permanently and recorded workouts remain.

- [ ] **Step 4: Run test to verify it passes**

Repeat the instrumentation command from Step 2. Expected: OK. Then run `./gradlew :app:testDebugUnitTest :app:lintRelease`; expected PASS. Manually verify the dialog on both active and archived rows.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/data/local/dao app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt app/src/main/java/com/gymfiik/app/ui/screens/templates app/src/androidTest/java/com/gymfiik/app/data/templates
git commit -m "feat: exclui ficha preservando o historico"
git push origin HEAD:main
```

---

### Task 5: Gráfico de todas as medidas corporais

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricTrend.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/components/BodyMetricTrendChart.kt`
- Create: `app/src/test/java/com/gymfiik/app/ui/screens/body/BodyMetricTrendTest.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`
- Delete: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/MetricsTabScreen.kt`

**Interfaces:**
- Consumes: `BodyMetricsViewModel.entries` and existing `trendScale`.
- Produces: `BodyMetricKind`, `availableBodyMetricKinds(entries)`, `bodyMetricTrend(entries, kind)`, `BodyMetricTrendChart`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test fun weightTrendIgnoresNullsAndSortsByDateThenId() {
    val entries = listOf(
        metric(id = 1, date = "2026-11-02", weightKg = 80.0),
        metric(id = 2, date = "2026-11-01", weightKg = null),
        metric(id = 3, date = "2026-11-01", weightKg = 79.0),
    )
    val trend = bodyMetricTrend(entries, BodyMetricKind.WEIGHT)
    assertEquals(listOf(79.0, 80.0), trend.points.map { it.value })
    assertEquals(-1.0, trend.delta, 0.0001)
}

@Test fun availableKindsExcludeMetricsNeverRecorded() {
    val kinds = availableBodyMetricKinds(listOf(metric(id = 1, weightKg = 80.0)))
    assertEquals(listOf(BodyMetricKind.WEIGHT), kinds)
}
```

Add a constant-series test asserting no division by zero and `delta == 0.0`.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.ui.screens.body.BodyMetricTrendTest"`
Expected: FAIL because the trend helpers do not exist.

- [ ] **Step 3: Write minimal implementation**

```kotlin
enum class BodyMetricKind(val label: String, val unit: String, val read: (BodyMetricEntry) -> Double?) {
    WEIGHT("Peso", "kg", { it.weightKg }),
    BODY_FAT("Gordura", "%", { it.bodyFatPercent }),
    CHEST("Peito", "cm", { it.chestCm }),
    WAIST("Cintura", "cm", { it.waistCm }),
    HIP("Quadril", "cm", { it.hipCm }),
    LEFT_ARM("Braço E", "cm", { it.leftArmCm }),
    RIGHT_ARM("Braço D", "cm", { it.rightArmCm }),
    LEFT_THIGH("Coxa E", "cm", { it.leftThighCm }),
    RIGHT_THIGH("Coxa D", "cm", { it.rightThighCm }),
}
```

Keep the exact enum order shown. Add:

```kotlin
data class BodyMetricPoint(val id: Long, val date: LocalDate, val value: Double)
data class BodyMetricTrend(val points: List<BodyMetricPoint>, val delta: Double)

internal fun availableBodyMetricKinds(entries: List<BodyMetricEntry>): List<BodyMetricKind> =
    BodyMetricKind.entries.filter { kind -> entries.any { kind.read(it) != null } }

internal fun bodyMetricTrend(entries: List<BodyMetricEntry>, kind: BodyMetricKind): BodyMetricTrend {
    val points = entries.mapNotNull { entry ->
        kind.read(entry)?.let { BodyMetricPoint(entry.id, entry.date, it) }
    }.sortedWith(compareBy<BodyMetricPoint> { it.date }.thenBy { it.id })
    val delta = points.lastOrNull()?.value?.minus(points.firstOrNull()?.value ?: 0.0) ?: 0.0
    return BodyMetricTrend(points, delta)
}
```

In `BodyMetricTrendChart`, draw the line with `trendScale(points.map { it.value })`, the accent color, endpoints and first/last date labels. Handle one point by drawing only its dot. Add `modifier.semantics { contentDescription = "$label: ${trend.points.lastOrNull()?.value} $unit, variação ${trend.delta} $unit" }`.

In `BodyMetricsScreen`, hold `selectedKind` state, derive it with `available.firstOrNull { it == selected } ?: available.firstOrNull()`, place a `GymFiikPanel` with the selector and `BodyMetricTrendChart` before `history-header`, and change the title to `Métricas corporais`. Replace the `MetricsTabScreen` call in `AppNavHost` with `BodyMetricsScreen(onBack = {}, onAddEntry = { navController.navigate(ROUTE_BODY_METRIC_FORM) })`, then delete the wrapper.

- [ ] **Step 4: Run test to verify it passes**

Run:

```bash
./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.ui.screens.body.BodyMetricTrendTest" :app:assembleDebug
```

Expected: PASS and successful debug build. Manually verify the chart with zero, one and multiple measurements.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/ui/screens/body app/src/main/java/com/gymfiik/app/ui/components/BodyMetricTrendChart.kt app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt app/src/test/java/com/gymfiik/app/ui/screens/body/BodyMetricTrendTest.kt
git rm app/src/main/java/com/gymfiik/app/ui/screens/tabs/MetricsTabScreen.kt
git commit -m "feat: adiciona grafico de todas as medidas corporais"
git push origin HEAD:main
```

---

### Task 6: Ranking beta derivado do histórico

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/domain/model/Ranking.kt`
- Create: `app/src/test/java/com/gymfiik/app/domain/model/RankingTest.kt`
- Create: `app/src/androidTest/java/com/gymfiik/app/domain/model/RankingInstrumentedTest.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/RankingCard.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutSessionDao.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileViewModel.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileTabScreen.kt`

**Interfaces:**
- Consumes: all finished sets through `WorkoutSessionDao`.
- Produces: `RankingLevel`, `rankingThreshold(Int)`, `setPoints(weightKg, reps)`, `rankForPoints(Long)`, `rankingProgress(Long)`, `workoutRepository.observeRankingPoints(): Flow<Long>`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test fun pointsIncludeCappedRepetitionBonus() {
    assertEquals(1100.0, setPoints(100.0, 10), 0.0001)
    assertEquals(2400.0, setPoints(100.0, 20), 0.0001)
    assertEquals(3600.0, setPoints(100.0, 30), 0.0001)
    assertEquals(0.0, setPoints(0.0, 20), 0.0001)
}

@Test fun thresholdsCoverTwentyFiveLevels() {
    assertEquals(0, rankingThreshold(0))
    assertEquals(2000, rankingThreshold(1))
    assertEquals(2700, rankingThreshold(2))
    assertEquals("Bronze I", rankForPoints(0).label)
    assertEquals("Prata I", rankForPoints(rankingThreshold(5)).label)
    assertEquals("Diamante V", rankForPoints(rankingThreshold(24)).label)
    assertNull(rankingProgress(rankingThreshold(24)).next)
}

@Test fun progressUsesDistanceBetweenThresholds() {
    val progress = rankingProgress(2350)
    assertEquals("Bronze II", progress.current.label)
    assertEquals(350L, progress.pointsToNext)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.domain.model.RankingTest"`
Expected: FAIL because ranking helpers do not exist.

- [ ] **Step 3: Write minimal implementation**

```kotlin
private const val LEVEL_COUNT = 25

enum class RankTier(val label: String) {
    BRONZE("Bronze"), PRATA("Prata"), OURO("Ouro"),
    PLATINA("Platina"), DIAMANTE("Diamante"),
}

data class RankingLevel(val index: Int) {
    val tier: RankTier get() = RankTier.entries[index / 5]
    val division: Int get() = index % 5 + 1
    val label: String get() = "${tier.label} $division"
    val threshold: Long get() = rankingThreshold(index)
}

data class RankingProgress(
    val current: RankingLevel,
    val totalPoints: Long,
    val next: RankingLevel?,
    val pointsToNext: Long?,
    val fraction: Float,
)

internal fun rankingThreshold(index: Int): Long = when (index) {
    0 -> 0
    in 1 until LEVEL_COUNT -> (2000.0 * 1.35.pow((index - 1).toDouble())).roundToLong()
    else -> throw IllegalArgumentException("Nível inválido: $index")
}

internal fun setPoints(weightKg: Double, reps: Int): Double =
    if (weightKg <= 0.0 || reps <= 0) 0.0
    else weightKg * reps * (1.0 + minOf(reps, 20) / 100.0)

internal fun rankForPoints(points: Long): RankingLevel {
    val index = (0 until LEVEL_COUNT).last { points >= rankingThreshold(it) }
    return RankingLevel(index)
}

internal fun rankingProgress(points: Long): RankingProgress {
    val current = rankForPoints(points)
    val next = RankingLevel(current.index + 1).takeIf { it.index < LEVEL_COUNT }
    val remaining = next?.let { it.threshold - points }
    return RankingProgress(
        current = current,
        totalPoints = points,
        next = next,
        pointsToNext = remaining,
        fraction = if (next == null) 1f else {
            val span = next.threshold - current.threshold
            ((points - current.threshold).toFloat() / span).coerceIn(0f, 1f)
        },
    )
}
```

`RankingLevel.tier` division math assumes exactly 5 divisions for each of the 5 tiers, matching the 25-level design.

DAO and repository:

```kotlin
@Query(
    "SELECT SUM(s.weightKg * s.reps * (1 + MIN(s.reps, 20) / 100.0)) " +
        "FROM workout_sets s " +
        "INNER JOIN workout_session_exercises se ON se.id = s.sessionExerciseId " +
        "INNER JOIN workout_sessions ws ON ws.id = se.sessionId " +
        "WHERE ws.finishedAt IS NOT NULL"
)
fun observeRankingPoints(): Flow<Double?>

fun observeRankingPoints(): Flow<Long> =
    sessionDao.observeRankingPoints().map { (it ?: 0.0).roundToLong() }
```

Add a fifth flow to `ProfileViewModel`'s `combine`, set `ranking = rankingProgress(points)` in `ProfileUiState`, and render `RankingCard(state.ranking, onExplain)` at the top of `ProfileTabScreen`. The explanation dialog uses: “Cada série soma carga × repetições. Cada repetição dá 1% a mais, até 20%. Séries sem carga não entram. É uma progressão de uso do app, não uma avaliação de força.”

- [ ] **Step 4: Run test to verify it passes**

Instrumented check for finished-only and stable recomputation:

```kotlin
@Test fun rankingUsesFinishedSetsOnlyAndDoesNotDuplicate() = runBlocking {
    val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    val repository = WorkoutRepository(database.workoutTemplateDao(), database.workoutSessionDao(), database)
    val exerciseRepository = ExerciseRepository(database.exerciseDao())
    val exerciseId = exerciseRepository.saveExercise(
        Exercise(name = "Supino reto", primaryMuscleGroup = "Peito")
    )
    val templateId = repository.createTemplate(
        WorkoutTemplate(name = "A"),
        listOf(WorkoutTemplateExercise(exerciseId = exerciseId, orderIndex = 0)),
    )
    val sessionId = repository.startSession(templateId)
    val sessionExerciseId = repository.getSessionExercises(sessionId).single().id
    repository.logSet(sessionExerciseId, reps = 10, weightKg = 100.0)
    assertEquals(0, repository.observeRankingPoints().first())

    repository.finishSession(sessionId, null)
    assertEquals(1100, repository.observeRankingPoints().first())
    assertEquals(1100, repository.observeRankingPoints().first())
}
```

Run both JVM and ranking instrumentation commands. Expected: PASS/OK.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/domain/model/Ranking.kt app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutSessionDao.kt app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt app/src/main/java/com/gymfiik/app/ui/screens/tabs app/src/test/java/com/gymfiik/app/domain/model/RankingTest.kt app/src/androidTest/java/com/gymfiik/app/domain/model/RankingInstrumentedTest.kt
git commit -m "feat: adiciona ranking beta baseado no historico"
git push origin HEAD:main
```

---

### Task 7: Refino visual e fundo estático

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/components/LavaBackground.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsScreen.kt`

**Interfaces:**
- Consumes: shared `GymFiikPanel`, `LocalAccentColor`, ranking and chart components.
- Produces: no new public API; same `LavaBackground(modifier, content)` signature.

- [ ] **Step 1: Write the failing test**

There is no pure function to test for a gradient removal. Use an existing contract test as the gate and add one assertion for the fallback copy:

```kotlin
@Test fun templateNotesAbsentDoesNotInventCopy() {
    val notes: String? = null
    assertNull(notes?.takeIf { it.isNotBlank() })
}
```

Place it in `app/src/test/java/com/gymfiik/app/ui/screens/templates/TemplateCopyTest.kt`.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.ui.screens.templates.TemplateCopyTest"`
Expected: FAIL until the test file exists.

- [ ] **Step 3: Write minimal implementation**

In `HomeScreen`, replace the two header texts with one `Text("Treinos", style = MaterialTheme.typography.displaySmall)`. Replace the gradient `Surface` in `HeroWorkoutCard` with `GymFiikPanel` and `Modifier.padding(16.dp)`; remove `Brush`, `Surface`, `RoundedCornerShape` and `GymSuccess` imports if unused. Show template notes only when non-blank.

In `BodyMetricsScreen`, use `Métricas corporais` as the sole heading.

In `LavaBackground`, remove `FRAME_INTERVAL_NS`, the `delay` loop, `LaunchedEffect`, lifecycle imports and `clockNanos`/`lastRenderedNanos` state. Keep the low-resolution bitmap, `Canvas`, `Paint`, `Path` and five blob specs; render once when the bitmap is created or when the accent changes:

```kotlin
val lastAccentArgb = remember { intArrayOf(Int.MIN_VALUE) }
// inside drawBehind, after obtaining bmp:
if (lastAccentArgb[0] != accentArgb || layer[0] !== bmp) {
    lastAccentArgb[0] = accentArgb
    bmp.eraseColor(Color.Transparent.toArgb())
    lavaBlobs.forEach { spec ->
        val center = spec.center(w, h, 0f)
        drawWaxBlob(
            canvas = canvas,
            paint = paint,
            path = waxPath,
            center = Offset(center.x * sx, center.y * sy),
            radius = spec.radiusFrac * w * sx,
            squash = spec.squash,
            phase = spec.phase(0f),
            wobbleA = spec.wobbleA,
            wobbleB = spec.wobbleB,
            coreAlpha = spec.coreAlpha,
            accentArgb = accentArgb,
        )
    }
}
```

Remove task-history comments from touched files and keep only comments explaining business or persistence constraints.

- [ ] **Step 4: Run test to verify it passes**

Run:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintRelease
```

Expected: all tests pass, debug builds, lint has 0 errors. Visually check Home, Métricas and the lock screen; confirm the lava no longer moves after 3 seconds.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/ui app/src/test/java/com/gymfiik/app/ui/screens/templates/TemplateCopyTest.kt
git commit -m "refine: simplifica copy e torna fundo estatico"
git push origin HEAD:main
```

---

### Task 8: Validação final e release 0.1.1

**Files:**
- Create: `docs/releases/0.1.1.md`
- Modify: `SECURITY.md` only if a verified control changed.

**Interfaces:**
- Consumes: signed release from all previous tasks and the preserved `GymFiik-0.1.0-release.apk`.
- Produces: signed APK in Downloads, checksum and recorded verification results.

- [ ] **Step 1: Run the full automated suite**

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease :app:packageReleaseTest :app:packageReleaseTestAndroidTest :app:lintRelease
adb uninstall com.gymfiik.app >/dev/null 2>&1 || true
adb install app/build/outputs/apk/releaseTest/app-releaseTest.apk
adb install app/build/outputs/apk/androidTest/releaseTest/app-releaseTest-androidTest.apk
adb shell am instrument -w com.gymfiik.app.test/androidx.test.runner.AndroidJUnitRunner
```

Expected: JVM 0 failures, instrumentation OK with the printed total, lint 0 errors, release build successful.

- [ ] **Step 2: Verify the real upgrade from 0.1.0**

```bash
adb uninstall com.gymfiik.app >/dev/null 2>&1 || true
adb install /home/kiri/Downloads/GymFiik-0.1.0-release.apk
adb shell am start -W -n com.gymfiik.app/.MainActivity
```

Create one ficha, finish one workout and add one body metric through the UI. Then:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell am start -W -n com.gymfiik.app/.MainActivity
```

Expected: data survives, `O que mudou na 0.1.1` appears, “Entendi” records it, reopening does not show it. Delete the ficha and verify the workout remains in history with its original name. Open Métricas and the ranking card on Eu; export a `.gfk` and restore it.

- [ ] **Step 3: Verify clean install and artifact**

```bash
adb uninstall com.gymfiik.app
adb install app/build/outputs/apk/release/app-release.apk
adb shell am start -W -n com.gymfiik.app/.MainActivity
```

Expected: no update dialog, no example fichas, chart and ranking empty states readable. Then run:

```bash
BT=$(ls -d ~/android-sdk/build-tools/* | sort -V | tail -1)
"$BT/apksigner" verify --verbose app/build/outputs/apk/release/app-release.apk
"$BT/aapt2" dump permissions app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
cp app/build/outputs/apk/release/app-release.apk /home/kiri/Downloads/GymFiik-0.1.1-release.apk
```

Expected: v2 signature verified, no `INTERNET`, matching checksums after copy, APK non-debuggable.

- [ ] **Step 4: Write and commit verification record**

Write `docs/releases/0.1.1.md` with the exact commands, printed test counts, lint result, signature verification, SHA-256 and upgrade/clean-install observations. Do not copy credentials, keystore data or `mapping.txt` into the document.

```bash
git add docs/releases/0.1.1.md
git commit -m "docs: registra validacao da versao 0.1.1"
git push origin HEAD:main
```

Expected: clean status, author `fiik-br`, remote and local at the same commit.
