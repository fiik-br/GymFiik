# GymFiik 0.1.2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Entregar a 0.1.2 com foto/banner de perfil, configurações gerais, novos grupos musculares, criação personalizada e referências no seletor de exercícios.

**Architecture:** Imagens de perfil ficam em `filesDir/profile_images` e seus caminhos no DataStore; o backup GFK1 recebe um bloco opcional `profile`. O catálogo usa migração Room v5 e uma lista central de grupos. O seletor é extraído para um arquivo próprio e chama `ExerciseRepository` para criar exercícios sem sair do fluxo.

**Tech Stack:** Kotlin, Jetpack Compose, Room 2.8.0/SQLCipher, DataStore, coroutines, JUnit4, AndroidJUnitRunner, AGP 9.4.1/R8.

**Spec:** `docs/superpowers/specs/2026-11-26-gymfiik-0-1-2-design.md`

## Global Constraints

- `versionCode = 3`, `versionName = "0.1.2"`, `minSdk = 26`, `targetSdk = 36`.
- App 100% offline, sem `INTERNET`, backend, biblioteca de crop ou nova dependência de produção.
- Backup permanece `GFK1`, criptografado, com limite de 32 MiB.
- Keystore, credenciais e `mapping.txt` fora do Git.
- Cada pacote recebe commit próprio com o usuário `fiik-br` e push para `origin/main`.
- Release final sem fichas de exemplo e sem diálogo de atualização em instalação limpa.

---

### Task 1: Versão e notas da 0.1.2

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/java/com/gymfiik/app/release/ReleaseNotes.kt`
- Modify: `app/src/test/java/com/gymfiik/app/release/ReleaseNotesTest.kt`

**Interfaces:**
- Consumes: `releaseNotesDecision` e `ReleaseNotesGate` da 0.1.1.
- Produces: quatro textos em `CURRENT_RELEASE_NOTES` para a versão 3.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun currentNotesDescribe012() {
    assertEquals(4, CURRENT_RELEASE_NOTES.size)
    assertTrue(CURRENT_RELEASE_NOTES.any { "foto de perfil" in it })
    assertTrue(CURRENT_RELEASE_NOTES.any { "personalizados" in it })
    assertTrue(CURRENT_RELEASE_NOTES.any { "engrenagem" in it })
    assertTrue(CURRENT_RELEASE_NOTES.all { it.isNotBlank() && '!' !in it })
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.release.ReleaseNotesTest"`
Expected: FAIL because the 0.1.1 copy does not mention the new features.

- [ ] **Step 3: Write minimal implementation**

Set `versionCode = 3` and `versionName = "0.1.2"`, then replace the notes with:

```kotlin
internal val CURRENT_RELEASE_NOTES = listOf(
    "Escolha sua foto de perfil e o banner na aba Eu.",
    "Use novos grupos musculares e crie exercícios personalizados.",
    "Veja fotos e dicas de execução ao escolher exercícios.",
    "Acesse configurações, backup e informações do app pela engrenagem.",
)
```

- [ ] **Step 4: Run test to verify it passes**

Repeat Step 2. Expected: PASS, including the existing upgrade/clean-install tests.

- [ ] **Step 5: Commit**

```bash
git add app/build.gradle.kts app/src/main/java/com/gymfiik/app/release/ReleaseNotes.kt app/src/test/java/com/gymfiik/app/release/ReleaseNotesTest.kt
git commit -m "feat: prepara versao e novidades da 0.1.2"
git push origin HEAD:main
```

---

### Task 2: Imagens de perfil e configurações

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/media/ProfileImageStore.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/profile/ProfileMediaViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/profile/ProfileHeader.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/profile/SettingsScreen.kt`
- Create: `app/src/androidTest/java/com/gymfiik/app/media/ProfileImageStoreInstrumentedTest.kt`
- Modify: `app/src/main/java/com/gymfiik/app/repository/SettingsRepository.kt`
- Modify: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/tabs/ProfileTabScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`
- Move: GitHub UI helpers from `ProfileTabScreen.kt` to `app/src/main/java/com/gymfiik/app/ui/components/GitHubLink.kt`

**Interfaces:**
- Consumes: `ProfileViewModel.currentAccentArgb`, `AccentPickerSheet`, Photo Picker and `BackupScreen`.
- Produces: `ProfileImageKind { PHOTO, BANNER }`; `ProfileImageStore.importImage(uri, kind): String`; `read(path, kind): ByteArray?`; `delete(path)`; `ProfileMediaViewModel.select(uri, kind)` and `remove(kind)`; `SettingsRepository.profilePhotoPath/profileBannerPath: Flow<String?>`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun importedPhotoCanBeReadAndDeleted() {
    val store = ProfileImageStore(context)
    val path = store.importImage(Uri.fromFile(fixtureJpeg), ProfileImageKind.PHOTO)

    assertTrue(File(path).isFile)
    assertTrue(path.contains("profile_images"))
    assertTrue(store.read(path, ProfileImageKind.PHOTO)!!.isNotEmpty())

    store.delete(path)
    assertFalse(File(path).exists())
}

@Test
fun importRejectsEmptyInput() {
    val store = ProfileImageStore(context)
    assertThrows(IOException::class.java) {
        store.importImage(Uri.fromFile(emptyFile), ProfileImageKind.BANNER)
    }
}
```

Create a 16×16 JPEG fixture in the test with `Bitmap.compress`. Do not add an image library.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:packageReleaseTest :app:packageReleaseTestAndroidTest`, install both APKs and run `-e class com.gymfiik.app.media.ProfileImageStoreInstrumentedTest`.
Expected: FAIL because `ProfileImageStore` does not exist.

- [ ] **Step 3: Write minimal implementation**

Implement bounded JPEG import with canonical containment:

```kotlin
enum class ProfileImageKind(val maxDimension: Int) {
    PHOTO(512),
    BANNER(1600),
}

fun importImage(uri: Uri, kind: ProfileImageKind): String {
    val source = context.contentResolver.openInputStream(uri)
        ?: throw IOException("Não foi possível abrir a imagem")
    val bytes = source.use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            if (output.size() > MAX_SOURCE_BYTES) throw IOException("Imagem muito grande")
        }
        output.toByteArray()
    }
    if (bytes.isEmpty()) throw IOException("Imagem vazia")
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        ?: throw IOException("Imagem inválida")
    val resized = bitmap.resizeWithin(kind.maxDimension)
    val target = File(directory, "${kind.name.lowercase()}-${UUID.randomUUID()}.jpg")
    FileOutputStream(target).use { resized.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    if (resized !== bitmap) bitmap.recycle()
    resized.recycle()
    return target.absolutePath
}
```

Implement `read` only when the canonical file is inside `profile_images`, and `delete` only for managed files. Use this exact resize helper, which never enlarges the source:

```kotlin
private fun Bitmap.resizeWithin(maxDimension: Int): Bitmap {
    val largestSide = maxOf(width, height)
    if (largestSide <= maxDimension) return this
    val scale = maxDimension.toFloat() / largestSide
    return Bitmap.createScaledBitmap(
        this,
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1),
        true,
    )
}
```

Add string preferences for both paths, instantiate the store in `AppContainer`, and expose selection/removal through `ProfileMediaViewModel` with `busy` and `error` state.

`ProfileHeader` shows the banner/avatar and gear; Photo Picker launches on tap. `SettingsScreen` contains accent, backup and `BuildConfig.VERSION_NAME` plus `GitHubLink`. Add the `settings` route and move accent/backup/GitHub actions out of the profile mini blocks.

- [ ] **Step 4: Run test to verify it passes**

Repeat the instrumented command. Expected: OK. Run `./gradlew :app:testDebugUnitTest :app:assembleDebug`; expected PASS and successful build. Manually check gallery selection, replacement, removal and settings navigation.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/media app/src/main/java/com/gymfiik/app/repository/SettingsRepository.kt app/src/main/java/com/gymfiik/app/GymFiikApplication.kt app/src/main/java/com/gymfiik/app/ui app/src/androidTest/java/com/gymfiik/app/media/ProfileImageStoreInstrumentedTest.kt
git commit -m "feat: adiciona foto banner e configuracoes do perfil"
git push origin HEAD:main
```

---

### Task 3: Perfil dentro do GFK1

**Files:**
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupPayload.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupValidator.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupManager.kt`
- Modify: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt`
- Modify: `app/src/test/java/com/gymfiik/app/data/backup/BackupPayloadJsonTest.kt`
- Modify: `app/src/androidTest/java/com/gymfiik/app/data/backup/BackupFlowInstrumentedTest.kt`

**Interfaces:**
- Consumes: `ProfileImageStore` and profile paths from Task 2.
- Produces: `BackupImage(base64: String)`; `BackupProfile(photo: BackupImage?, banner: BackupImage?)`; optional `BackupPayload.profile: BackupProfile? = null`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun profileImagesSurviveJsonRoundtrip() {
    val payload = samplePayload().copy(
        profile = BackupProfile(
            photo = BackupImage("cGhvdG8="),
            banner = BackupImage("YmFubmVy"),
        ),
    )
    assertEquals(payload, parseBackupPayload(payload.toJsonBytes()))
}

@Test
fun backupWithoutProfileKeepsCompatibility() {
    val payload = samplePayload().copy(profile = null)
    assertNull(parseBackupPayload(payload.toJsonBytes()).profile)
}
```

Add an instrumented restore test: existing profile files are replaced on a payload containing `profile`; an old payload without `profile` leaves current files untouched.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.data.backup.BackupPayloadJsonTest"`
Expected: FAIL because `BackupProfile` does not exist.

- [ ] **Step 3: Write minimal implementation**

Add the optional models and JSON mapping:

```kotlin
data class BackupImage(val base64: String)
data class BackupProfile(val photo: BackupImage? = null, val banner: BackupImage? = null)

// BackupPayload gains:
val profile: BackupProfile? = null,

// Export JSON:
profile?.let { value ->
    put("profile", JSONObject().apply {
        value.photo?.let { put("photo", JSONObject().put("base64", it.base64)) }
        value.banner?.let { put("banner", JSONObject().put("base64", it.base64)) }
    })
}

// Parser:
profile = root.optJSONObject("profile")?.let { profile ->
    BackupProfile(
        photo = profile.optJSONObject("photo")?.let { BackupImage(it.getString("base64")) },
        banner = profile.optJSONObject("banner")?.let { BackupImage(it.getString("base64")) },
    )
}
```

Export each present path with `ProfileImageStore.read`; a missing referenced file throws `BackupPhotoUnavailableException`. Restore writes new files and updates DataStore only after success. A null payload profile preserves current images; a present block replaces the fields it contains and removes fields absent from that block. Validate base64 with `Base64.getDecoder().decode` before any write.

- [ ] **Step 4: Run test to verify it passes**

Run the JVM test and the modified backup instrumentation class. Expected: PASS/OK.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/data/backup app/src/main/java/com/gymfiik/app/GymFiikApplication.kt app/src/test/java/com/gymfiik/app/data/backup app/src/androidTest/java/com/gymfiik/app/data/backup/BackupFlowInstrumentedTest.kt
git commit -m "feat: inclui foto e banner no backup gfk"
git push origin HEAD:main
```

---

### Task 4: Room v5, novos grupos e catálogo

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/domain/model/MuscleGroups.kt`
- Create: `app/src/test/java/com/gymfiik/app/domain/model/MuscleGroupsTest.kt`
- Create: `app/src/androidTest/java/com/gymfiik/app/data/local/MuscleGroupMigrationInstrumentedTest.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/AppDatabase.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/local/DatabaseMigrations.kt`
- Modify: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/seed/SeedExercises.kt`
- Modify: `app/src/main/java/com/gymfiik/app/data/backup/BackupManager.kt`
- Modify: `app/src/test/java/com/gymfiik/app/data/seed/CatalogSeedTest.kt`
- Generate: `app/schemas/com.gymfiik.app.data.local.AppDatabase/5.json`

**Interfaces:**
- Consumes: exported Room schema 4 and `applyCatalogSeed`.
- Produces: `MUSCLE_GROUPS: List<String>` with the 14 approved labels; `normalizeMuscleGroup(value: String): String`; `MIGRATION_4_5`.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun costasNormalizesToDorsais() {
    assertEquals("Dorsais", normalizeMuscleGroup("Costas"))
    assertEquals("Core", normalizeMuscleGroup("Core"))
}

@Test
fun migrationRenamesExistingMuscleGroup() {
    helper.createDatabase(DB_NAME, 4).use { db ->
        db.execSQL("INSERT INTO exercises (id,name,primaryMuscleGroup,equipment,notes,photoUri,active,createdAt) VALUES (1,'Puxada','Costas','Polia',NULL,NULL,1,1)")
    }
    helper.runMigrationsAndValidate(DB_NAME, 5, true, MIGRATION_4_5).use { db ->
        db.query("SELECT primaryMuscleGroup FROM exercises WHERE id=1").use {
            assertTrue(it.moveToFirst())
            assertEquals("Dorsais", it.getString(0))
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run the migration instrumentation class. Expected: FAIL because version 5 and `MIGRATION_4_5` do not exist.

- [ ] **Step 3: Write minimal implementation**

```kotlin
val MUSCLE_GROUPS = listOf(
    "Peito", "Dorsais", "Lombar", "Ombro", "Trapézio", "Bíceps", "Tríceps",
    "Antebraço", "Pernas", "Glúteos", "Adutores", "Abdutores", "Panturrilha", "Core",
)

fun normalizeMuscleGroup(value: String): String =
    if (value == "Costas") "Dorsais" else value

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE exercises SET primaryMuscleGroup = 'Dorsais' WHERE primaryMuscleGroup = 'Costas'")
        applyCatalogSeed(db)
    }
}
```

Set `AppDatabase` to version 5, register the migration and generate `5.json`. Add constants for the six new areas and 36 exercises to `SeedExercises.kt`, six per area with distinct names. Update `CatalogSeedTest` to expect all 14 areas and at least six items per new area. Normalize restored exercises with `copy(primaryMuscleGroup = exercise.primaryMuscleGroup?.let(::normalizeMuscleGroup))`.

- [ ] **Step 4: Run test to verify it passes**

Run the migration instrumentation, `CatalogSeedTest`, `CatalogSeedInstrumentedTest` and `MuscleGroupsTest`. Expected: PASS/OK and schema 5 present.

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: amplia grupos musculares e catalogo de exercicios"
git push origin HEAD:main
```

---

### Task 5: Seletor, referências e exercício personalizado

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/ExercisePickerDialog.kt`
- Create: `app/src/test/java/com/gymfiik/app/ui/screens/templates/ExercisePickerTest.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateFormScreen.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateViewModel.kt`
- Modify: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseViewModel.kt`

**Interfaces:**
- Consumes: `MUSCLE_GROUPS`, `ExercisePhoto`, active exercises and `ExerciseRepository.saveExercise`.
- Produces: `normalizedExerciseName(value: String): String`; `WorkoutTemplateViewModel.createCustomExercise(name, group, onComplete: (Result<Long>) -> Unit)`; `ExercisePickerDialog` with details and custom-creation callbacks.

- [ ] **Step 1: Write the failing test**

```kotlin
@Test
fun duplicateDetectionIgnoresCaseAccentsAndSpaces() {
    assertEquals("supino reto", normalizedExerciseName("  SUPINO   Réto ")
}

@Test
fun createdExerciseIsValidBeforeSaving() {
    val duplicate = normalizedExerciseName("Supino Réto")
    assertEquals(duplicate, normalizedExerciseName("supino reto"))
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.gymfiik.app.ui.screens.templates.ExercisePickerTest"`
Expected: FAIL because `normalizedExerciseName` does not exist.

- [ ] **Step 3: Write minimal implementation**

```kotlin
internal fun normalizedExerciseName(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase()
        .replace("\\s+".toRegex(), " ")
```

In the ViewModel:

```kotlin
fun createCustomExercise(
    name: String,
    muscleGroup: String,
    onComplete: (Result<Long>) -> Unit,
) {
    viewModelScope.launch {
        val result = runCatching {
            require(muscleGroup in MUSCLE_GROUPS) { "Escolha um grupo muscular" }
            require(validateExerciseInput(name, primaryMuscleGroup = muscleGroup).valid) {
                "Informe um nome válido"
            }
            val duplicate = exerciseRepository.observeActiveExercises().first().any {
                normalizedExerciseName(it.name) == normalizedExerciseName(name)
            }
            require(!duplicate) { "Esse exercício já está no catálogo" }
            exerciseRepository.saveExercise(
                Exercise(name = name.trim(), primaryMuscleGroup = muscleGroup),
            )
        }
        onComplete(result)
    }
}
```

Move the picker to `ExercisePickerDialog.kt`. Add thumbnails, selection count, an info button with `ExercisePhoto`/`notes`, a fixed custom-creation action and the empty-search action. The custom form keeps name and group on validation failure, selects the returned id and remains in the picker. Use the existing `ExercisePickerDialog` call from the ficha form and add only the new callbacks.

- [ ] **Step 4: Run test to verify it passes**

Run the JVM test and `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Manually verify selection across filters, details without changing selection, empty-search creation and duplicate rejection.

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/gymfiik/app/ui/screens/templates app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseViewModel.kt app/src/test/java/com/gymfiik/app/ui/screens/templates/ExercisePickerTest.kt
git commit -m "feat: melhora seletor e cria exercicio personalizado"
git push origin HEAD:main
```

---

### Task 6: Validação e release 0.1.2

**Files:**
- Create: `docs/releases/0.1.2.md`

**Interfaces:**
- Consumes: all previous tasks and preserved `GymFiik-0.1.1-release.apk`.
- Produces: signed APK in Downloads, checksum and verification record.

- [ ] **Step 1: Run the full automated suite**

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease :app:packageReleaseTest :app:packageReleaseTestAndroidTest :app:lintRelease
adb uninstall com.gymfiik.app >/dev/null 2>&1 || true
adb install app/build/outputs/apk/releaseTest/app-releaseTest.apk
adb install app/build/outputs/apk/androidTest/releaseTest/app-releaseTest-androidTest.apk
adb shell am instrument -w com.gymfiik.app.test/androidx.test.runner.AndroidJUnitRunner
```

Expected: JVM and instrumentation 0 failures, lint 0 errors, release build successful.

- [ ] **Step 2: Verify upgrade and clean install**

Install 0.1.1, create a ficha with an exercise in `Costas`, a completed set and a metric, then install the 0.1.2 release with `adb install -r`.

Expected: the update dialog appears once; the old exercise shows `Dorsais`; gallery-selected photo and banner survive reopen and backup/restore; settings opens accent/backup/about; picker details and custom creation work. On clean install, no dialog and no seed fichas.

- [ ] **Step 3: Verify artifact and record evidence**

```bash
BT=$(ls -d ~/android-sdk/build-tools/* | sort -V | tail -1)
"$BT/apksigner" verify --verbose app/build/outputs/apk/release/app-release.apk
"$BT/aapt2" dump permissions app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
cp app/build/outputs/apk/release/app-release.apk /home/kiri/Downloads/GymFiik-0.1.2-release.apk
```

Write the actual test counts, signature, permissions, SHA-256 and upgrade observations in `docs/releases/0.1.2.md`.

- [ ] **Step 4: Commit**

```bash
git add -f docs/releases/0.1.2.md
git commit -m "docs: registra validacao da versao 0.1.2"
git push origin HEAD:main
```

Expected: clean status except the pre-existing local `.gitignore` modification, user `fiik-br`, local and remote at the same commit.
