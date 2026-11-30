# GymFiik 0.1.3 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar a 0.1.3 com reordenação de fichas, exclusões, cartões de série, privacidade opcional, base visual FORJA e ferramentas de cronômetro e 1RM.

**Architecture:** Room v6 adiciona `sortOrder` e `custom`; o backup GFK1 normaliza campos novos. A base visual troca tema, tipografia e navegação para quatro abas. Ferramentas e configurações seguem o padrão de ViewModels locais e dados offline.

**Tech Stack:** Kotlin, Compose, Room 2.8/SQLCipher, DataStore, fontes OFL empacotadas, JUnit4, AndroidJUnitRunner, AGP 9.4.1/R8.

**Spec:** `docs/superpowers/specs/2026-11-30-gymfiik-0-1-3-design.md`

## Global Constraints

- `versionCode = 4`, `versionName = "0.1.3"`, `minSdk = 26`, `targetSdk = 36`.
- App 100% offline, sem `INTERNET`, sem backend e sem bibliotecas de imagem/drag-and-drop.
- Backup permanece `GFK1`, criptografado e limitado a 32 MiB.
- Fontes Alatsi, Instrument Sans e Red Hat Mono são OFL-1.1 e devem ser empacotadas com `OFL.txt`.
- Tema claro FORJA: fundo `#FAF8FF`, superfície contêiner `#EDEDF9`, texto `#1A1B23`, destaque `#EE6735`, sucesso `#15803D`, erro `#BA1A1A`.
- Navegação final: Treinos, Fichas, Evolução, Perfil.
- Descanso sem alvo continua sem timer; 1RM usa Epley; cronômetro usa presets 30/60/90/120 s.
- Keystore, credenciais e `mapping.txt` fora do Git; commits com o usuário Git existente.

---

### Task 1: Versão e notas da 0.1.3

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/java/com/gymfiik/app/release/ReleaseNotes.kt`
- Modify: `app/src/test/java/com/gymfiik/app/release/ReleaseNotesTest.kt`

- [ ] **Step 1: Escrever o teste que falha**

```kotlin
@Test
fun currentNotesDescribe013() {
    assertEquals(5, CURRENT_RELEASE_NOTES.size)
    assertTrue(CURRENT_RELEASE_NOTES.any { "cronômetro" in it })
    assertTrue(CURRENT_RELEASE_NOTES.any { "fichas ativas" in it })
}
```

- [ ] **Step 2: Rodar e confirmar falha**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.release.ReleaseNotesTest"`
Expected: FAIL com 4 notas da 0.1.2.

- [ ] **Step 3: Implementar**

`versionCode = 4`, `versionName = "0.1.3"` e notas:

```kotlin
internal val CURRENT_RELEASE_NOTES = listOf(
    "Arraste suas fichas ativas para escolher a ordem.",
    "Exclua exercícios personalizados e séries registradas por engano.",
    "Veja cada série em um cartão e acompanhe o descanso com mais clareza.",
    "Use o cronômetro e calcule sua carga 1RM pela tela inicial.",
    "Escolha nas configurações se quer bloquear print e entrada no app.",
)
```

- [ ] **Step 4: Rodar e confirmar aprovação**

Repetir o comando do passo 2. Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/gymfiik/app/release/ReleaseNotes.kt app/src/test/java/com/gymfiik/app/release/ReleaseNotesTest.kt
git commit -m "feat: prepara versao e novidades da 0.1.3"
git push origin HEAD:main
```

---

### Task 2: Room v6, ordem e exercícios personalizados

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutTemplateEntity.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/entities/ExerciseEntity.kt`
- Modify: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutTemplate.kt`
- Modify: `app/src/main/java/com/gymfiik/app/domain/model/Exercise.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/mappers/WorkoutMappers.kt` e `ExerciseMappers.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/DatabaseMigrations.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutTemplateDao.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/dao/ExerciseDao.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/ExerciseRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupPayload.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupManager.kt`
- Generate: `app/schemas/com.gymfiik.app.data.local.AppDatabase/6.json`
- Test: `app/src/androidTest/java/com/gymfiik/app/data/local/OrderAndCustomMigrationInstrumentedTest.kt`

**Interfaces:**
- Consumes: schema 5, `SEED_EXERCISES`, `applyCatalogSeed`.
- Produces: `WorkoutTemplate.sortOrder: Int`, `Exercise.custom: Boolean`, `WorkoutRepository.reorderTemplates(ids: List<Long>)`, `ExerciseRepository.deleteCustomExercise(id: Long)`.

- [ ] **Step 1: Teste de migração e normalização**

```kotlin
@Test
fun migrationAddsOrderAndCustomFlag() {
    helper.createDatabase(DB_NAME, 5).use { db ->
        db.execSQL("INSERT INTO workout_templates (id,name,notes,active,createdAt,updatedAt) VALUES (1,'Segunda',NULL,1,1,1)")
        db.execSQL("INSERT INTO workout_templates (id,name,notes,active,createdAt,updatedAt) VALUES (2,'Quinta',NULL,1,1,1)")
        db.execSQL("INSERT INTO exercises (id,name,primaryMuscleGroup,equipment,notes,photoUri,active,createdAt) VALUES (1,'Meu exercicio','Peito',NULL,NULL,NULL,1,1)")
    }
    helper.runMigrationsAndValidate(DB_NAME, 6, true, MIGRATION_5_6).use { db ->
        db.query("SELECT name FROM workout_templates ORDER BY sortOrder").use {
            assertTrue(it.moveToFirst()); assertEquals("Quinta", it.getString(0))
        }
        db.query("SELECT custom FROM exercises WHERE id=1").use {
            assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0))
        }
    }
}
```

- [ ] **Step 2: Rodar e confirmar falha**

Run: `:app:packageReleaseTest :app:packageReleaseTestAndroidTest` + instrumentação da classe.
Expected: FAIL porque `MIGRATION_5_6` não existe.

- [ ] **Step 3: Implementar migração**

```kotlin
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE workout_templates ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE exercises ADD COLUMN custom INTEGER NOT NULL DEFAULT 0")
        val names = db.query("SELECT id,name FROM workout_templates ORDER BY name").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1))
            }
        }
        names.forEachIndexed { index, (id, _) ->
            db.execSQL("UPDATE workout_templates SET sortOrder=? WHERE id=?", arrayOf(index, id))
        }
        val seedNames = SEED_EXERCISES.map { it.name }.toSet()
        db.query("SELECT id,name FROM exercises").use { cursor ->
            val rows = buildList {
                while (cursor.moveToNext()) add(cursor.getLong(0) to cursor.getString(1))
            }
            rows.forEach { (id, name) ->
                db.execSQL(
                    "UPDATE exercises SET custom=? WHERE id=?",
                    arrayOf(if (name in seedNames) 0 else 1, id),
                )
            }
        }
        applyCatalogSeed(db)
    }
}
```

- [ ] **Step 4: Implementar domínio, DAO e repositório**

- Adicionar campos ao domínio e mapeadores; `Exercise.custom` padrão `false`, `WorkoutTemplate.sortOrder` padrão `0`.
- DAO: `SELECT * FROM workout_templates WHERE active=1 ORDER BY sortOrder,name`, `SELECT * FROM workout_templates ORDER BY sortOrder,name`, `SELECT COUNT(*) FROM workout_session_exercises WHERE exerciseId=:exerciseId`.
- `reorderTemplates(ids)`: transação que confirma ids ativos e grava `sortOrder=index`.
- `deleteCustomExercise(id)`: contar uso; sem uso apaga linha e foto gerenciada; com uso chama `deactivateExercise` e devolve resultado explícito.
- Backup: `sortOrder`/`custom` opcionais; ausência normalizada na restauração.

- [ ] **Step 5: Rodar testes e commit**

Rodar suite JVM, migração, seed e backup. Commit: `feat: adiciona ordem e marcacao de exercicios personalizados`.

---

### Task 3: Base visual FORJA e navegação

**Files:**
- Create assets: `app/src/main/assets/fonts/Alatsi-Regular.ttf`, `InstrumentSans[wdth,wght].ttf`, `RedHatMono[wght].ttf`, `OFL-Alatsi.txt`, `OFL-InstrumentSans.txt`, `OFL-RedHatMono.txt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/theme/Color.kt`, `Type.kt`, `Theme.kt`, `GymFiikColors.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppDestinations.kt`, `AppNavHost.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeScreen.kt`, `HomeViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/FichasTabScreen.kt`

**Fontes OFL (download direto):**
- `https://raw.githubusercontent.com/google/fonts/main/ofl/alatsi/Alatsi-Regular.ttf`
- `https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/InstrumentSans%5Bwdth%2Cwght%5D.ttf`
- `https://raw.githubusercontent.com/google/fonts/main/ofl/redhatmono/RedHatMono%5Bwght%5D.ttf`
- Licenças: `https://raw.githubusercontent.com/google/fonts/main/ofl/alatsi/OFL.txt`, `https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/OFL.txt`, `https://raw.githubusercontent.com/google/fonts/main/ofl/redhatmono/OFL.txt`

- [ ] **Step 1: Baixar assets e licenças**

```bash
mkdir -p app/src/main/assets/fonts
curl -fsSL -o app/src/main/assets/fonts/Alatsi-Regular.ttf https://raw.githubusercontent.com/google/fonts/main/ofl/alatsi/Alatsi-Regular.ttf
curl -fsSL -o 'app/src/main/assets/fonts/InstrumentSans[wdth,wght].ttf' 'https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/InstrumentSans%5Bwdth%2Cwght%5D.ttf'
curl -fsSL -o 'app/src/main/assets/fonts/RedHatMono[wght].ttf' 'https://raw.githubusercontent.com/google/fonts/main/ofl/redhatmono/RedHatMono%5Bwght%5D.ttf'
curl -fsSL -o app/src/main/assets/fonts/OFL-Alatsi.txt https://raw.githubusercontent.com/google/fonts/main/ofl/alatsi/OFL.txt
curl -fsSL -o app/src/main/assets/fonts/OFL-InstrumentSans.txt https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/OFL.txt
curl -fsSL -o app/src/main/assets/fonts/OFL-RedHatMono.txt https://raw.githubusercontent.com/google/fonts/main/ofl/redhatmono/OFL.txt
```

Expected: seis arquivos com tamanho maior que zero.

- [ ] **Step 2: Teste de tokens**

```kotlin
@Test
fun forjaTokensAreExact() {
    assertEquals("#EE6735", ForjaColors.Accent.hex)
    assertEquals("#FAF8FF", ForjaColors.Background.hex)
    assertEquals(4, AppDestinations.bottomTabs.size)
}
```

- [ ] **Step 3: Implementar tema e tipografia**

- Definir `ForjaColors` com `const val Accent = "#EE6735"`, `const val Background = "#FAF8FF"`, `const val SurfaceContainer = "#EDEDF9"`, `const val OnSurface = "#1A1B23"`, `const val Success = "#15803D"` e `const val Error = "#BA1A1A"`; light como padrão, mantendo dark atual como fallback.
- `Type.kt`: `FontFamily` com `Font(R.font.alatsi_regular)` etc.; `displaySmall/headline*` com Alatsi, `body/title/label` com Instrument Sans, `GymFiikTypography.mono*` com Red Hat Mono.
- Atualizar `Theme.kt` para usar as cores FORJA.

- [ ] **Step 4: Implementar navegação e Home**

- `AppDestinations.bottomTabs`: Treinos, Fichas, Evolução, Perfil.
- `AppNavHost`: rotas existentes reorganizadas; `BodyMetricsScreen` na aba Evolução; `ProfileTabScreen` na aba Perfil; `WorkoutTemplatesScreen` na aba Fichas.
- Home com header real, card de treino da primeira ficha ativa, áreas rápidas e fichas com progresso real; sem dados inventados.
- `GymFiikBottomBar` usa quatro destinos.

- [ ] **Step 5: Rodar testes e commit**

Rodar suite JVM, assembleDebug e smoke das abas. Commit: `feat: aplica base visual forja e navegacao com quatro abas`.

---

### Task 4: Exclusão de exercício personalizado na UI

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExercisesScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseViewModel.kt`
- Test: `app/src/test/java/com/gymfiik/app/repository/ExerciseDeletionTest.kt`
- Instrumented: `app/src/androidTest/java/com/gymfiik/app/repository/ExerciseDeletionInstrumentedTest.kt`

- [ ] **Step 1: Teste de regra**

```kotlin
@Test
fun unusedCustomExerciseIsDeletedUsedOneIsDeactivated() {
    assertEquals(DeleteOutcome.DELETED, exerciseDeleteOutcome(custom = true, usageCount = 0))
    assertEquals(DeleteOutcome.DEACTIVATED, exerciseDeleteOutcome(custom = true, usageCount = 1))
    assertEquals(DeleteOutcome.NOT_ALLOWED, exerciseDeleteOutcome(custom = false, usageCount = 0))
}
```

- [ ] **Step 2: Rodar e confirmar falha**

Expected: FAIL porque `DeleteOutcome` não existe.

- [ ] **Step 3: Implementar**

- `enum class DeleteOutcome { DELETED, DEACTIVATED, NOT_ALLOWED }` no repositório.
- `fun exerciseDeleteOutcome(custom: Boolean, usageCount: Int): DeleteOutcome` retorna `NOT_ALLOWED` para exercício seed, `DEACTIVATED` quando `usageCount > 0` e `DELETED` quando personalizado e sem uso.
- ViewModel expõe `delete(exerciseId)` e `lastDeleteOutcome`; a tela mostra snackbar/dialog conforme o resultado.
- Ação aparece apenas quando `exercise.custom && exercise.active`.
- Confirmar exclusão física com texto diferente da desativação.

- [ ] **Step 4: Rodar testes e commit**

Commit: `feat: permite excluir exercicios personalizados`.

---

### Task 5: Cartões de série, descanso e exclusão de série

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionViewModel.kt`
- Test: `app/src/test/java/com/gymfiik/app/ui/screens/session/SetRemovalTest.kt`
- Instrumented: `app/src/androidTest/java/com/gymfiik/app/ui/screens/session/SetRemovalInstrumentedTest.kt`

- [ ] **Step 1: Teste de remoção**

```kotlin
@Test
fun removingLastSetFallsBackToPreviousWeight() {
    val sets = listOf(
        WorkoutSet(id = 1, sessionExerciseId = 9, setNumber = 1, reps = 10, weightKg = 90.0),
        WorkoutSet(id = 2, sessionExerciseId = 9, setNumber = 2, reps = 10, weightKg = 100.0),
    )
    val remaining = removeSetAndResequence(sets, 2)

    assertEquals(listOf(1L), remaining.map { it.id })
    assertEquals(1, remaining[0].setNumber)
    assertEquals(90.0, lastWeightForPrefill(remaining), 0.01)
}
```

- [ ] **Step 2: Rodar e confirmar falha**

Expected: FAIL porque as funções não existem.

- [ ] **Step 3: Implementar**

- `removeSetAndResequence` e `lastWeightForPrefill` como funções puras.
- ViewModel ganha `deleteSet(setId)` público, remove do estado, cancela undo candidate se aplicável e chama repositório.
- Cada série concluída vira cartão com número, reps/carga/RPE e botão **Excluir**; confirmação curta.
- RestBar usa tokens FORJA e mantém `Pular`.

- [ ] **Step 4: Rodar testes e commit**

Commit: `feat: mostra series em cartoes e permite excluir serie`.

---

### Task 6: Cronômetro e carga 1RM

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tools/StopwatchViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tools/StopwatchScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tools/OneRm.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/tools/OneRmScreen.kt`
- Create testes JVM correspondentes
- Modify: `AppNavHost.kt`, `HomeScreen.kt`

**Interfaces:**
- `oneRmEpley(weightKg: Double, reps: Int): Double`
- `StopwatchUiState(elapsedMillis: Long, running: Boolean)`
- `StopwatchViewModel.start/pause/reset/usePreset(seconds: Int)`

- [ ] **Step 1: Testes**

```kotlin
@Test
fun epleyUsesStandardFormula() {
    assertEquals(112.0, oneRmEpley(80.0, 12), 0.01)
}

@Test
fun presetSetsElapsedTime() {
    val vm = StopwatchViewModel(now = { 0L })
    vm.usePreset(90)
    assertEquals(90_000L, vm.state.value.elapsedMillis)
}
```

- [ ] **Step 2: Rodar e confirmar falha**

Expected: FAIL porque `oneRmEpley`/`StopwatchViewModel` não existem.

- [ ] **Step 3: Implementar**

- Epley puro com validação: carga > 0, repetições entre 1 e 30.
- Stopwatch com `elapsedRealtime` injetável, presets e estado sobrevivendo a rotação via ViewModel.
- Telas com tokens FORJA e sem permissão nova.

- [ ] **Step 4: Rodar testes e commit**

Commit: `feat: adiciona cronometro e calculo de 1rm`.

---

### Task 7: Configurações de privacidade

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/repository/SettingsRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/profile/SettingsScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/MainActivity.kt`
- Modify: `SECURITY.md`
- Testes JVM e instrumentados

- [ ] **Step 1: Teste de padrão**

```kotlin
@Test
fun privacyPreferencesDefaultToFalse() {
    assertFalse(DEFAULT_BLOCK_SCREEN_CAPTURE)
    assertFalse(DEFAULT_BLOCK_ON_LAUNCH)
}
```

- [ ] **Step 2: Rodar e confirmar falha**

Expected: FAIL porque as preferências não existem.

- [ ] **Step 3: Implementar**

- Chaves `block_screen_capture` e `block_on_launch`, padrão `false`; constantes `DEFAULT_BLOCK_SCREEN_CAPTURE = false` e `DEFAULT_BLOCK_ON_LAUNCH = false` no companion de `SettingsRepository`.
- Switches em Configurações com descrição do efeito.
- `MainActivity` aplica `FLAG_SECURE` apenas se a preferência estiver ligada; `enableLock()` apenas se `blockOnLaunch` e dispositivo seguro.
- Efeitos na próxima abertura; `SECURITY.md` documenta risco.

- [ ] **Step 4: Rodar testes e commit**

Commit: `feat: adiciona opcoes de bloqueio de tela e entrada`.

---

### Task 8: Validação e release 0.1.3

**Files:**
- Create: `docs/releases/0.1.3.md`

- [ ] **Step 1: Suíte completa**

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease :app:packageReleaseTest :app:packageReleaseTestAndroidTest :app:lintRelease
adb uninstall com.gymfiik.app >/dev/null 2>&1 || true
adb install app/build/outputs/apk/releaseTest/app-releaseTest.apk
adb install app/build/outputs/apk/androidTest/releaseTest/app-releaseTest-androidTest.apk
adb shell am instrument -w com.gymfiik.app.test/androidx.test.runner.AndroidJUnitRunner
```

Expected: 0 falhas e lint 0 erros.

- [ ] **Step 2: Smoke real**

Instalar 0.1.2, criar dados, atualizar para 0.1.3 sem apagar. Verificar ordem persistida, exclusões, cartões, descanso, quatro abas, fontes, cronômetro, 1RM, privacidade e novidades. Depois instalação limpa sem diálogo e sem fichas seed.

- [ ] **Step 3: Artefato e documento**

Verificar assinatura, ausência de `INTERNET`, copiar APK para Downloads, registrar SHA-256 e evidências em `docs/releases/0.1.3.md`.

- [ ] **Step 4: Commit**

```bash
git add -f docs/releases/0.1.3.md
git commit -m "docs: registra validacao da versao 0.1.3"
git push origin HEAD:main
```
