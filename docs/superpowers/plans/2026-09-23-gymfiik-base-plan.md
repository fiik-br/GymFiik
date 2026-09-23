# GymFiik — Implementation Plan da primeira base

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Criar a primeira versão local do app Android de academia com fichas de treino, exercícios com foto, sessões de treino, histórico e métricas corporais.

**Architecture:** App Android nativo em módulo único usando Kotlin, Jetpack Compose, Room, MVVM, Repository e StateFlow. A UI observa ViewModels; ViewModels delegam persistência a repositories; repositories usam Room localmente.

**Tech Stack:** Kotlin, Jetpack Compose, Room, Coroutines/Flow, Compose Navigation, Material 3, Android Gradle Plugin, JUnit.

**Spec:** `docs/superpowers/specs/2026-09-23-gymfiik-base-design.md`

## Global Constraints

- Kotlin nativo com Jetpack Compose.
- Persistência somente local com Room/SQLite.
- Offline-first.
- Não perder histórico ao editar exercício/ficha.
- Exercício pode ter foto local opcional.
- Foto deve ser copiada para armazenamento interno do app.
- O projeto ainda não é um repositório Git; não inicializar Git sem autorização do usuário.
- Validar build e fluxo no aparelho físico via ADB.
- Package name alvo: `com.gymfiik.app`.

## File Structure

### Build/config
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `app/build.gradle.kts`
- Create: `app/proguard-rules.pro`
- Create: `local.properties` — não commitável; criada localmente se necessário

### App base
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/gymfiik/app/MainActivity.kt`
- Create: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`

### Domain/model
- Create: `app/src/main/java/com/gymfiik/app/domain/model/Exercise.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutTemplate.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutSession.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/BodyMetricEntry.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/ValidationResult.kt`

### Data/local
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/ExerciseEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutTemplateEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutTemplateExerciseEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutSessionEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutSessionExerciseEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/WorkoutSetEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/entities/BodyMetricEntryEntity.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/dao/ExerciseDao.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutTemplateDao.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/dao/WorkoutSessionDao.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/dao/BodyMetricDao.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/AppDatabase.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/mappers/ExerciseMappers.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/mappers/WorkoutMappers.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/mappers/BodyMetricMappers.kt`

### Repository
- Create: `app/src/main/java/com/gymfiik/app/repository/ExerciseRepository.kt`
- Create: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt`
- Create: `app/src/main/java/com/gymfiik/app/repository/BodyMetricsRepository.kt`

### Image storage
- Create: `app/src/main/java/com/gymfiik/app/media/ExerciseImageStore.kt`

### UI/viewmodels/screens
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExercisesScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseFormScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateFormScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/history/WorkoutHistoryScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricFormScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeViewModel.kt`

### Tests
- Create: `app/src/test/java/com/gymfiik/app/domain/model/ValidationResultTest.kt`
- Create: `app/src/test/java/com/gymfiik/app/data/local/mappers/ExerciseMappersTest.kt`
- Create: `app/src/test/java/com/gymfiik/app/repository/BodyMetricsValidationTest.kt`

---

### Task 1: Preparar configuração mínima do Android SDK

**Files:**
- Create: `local.properties` — apenas se necessário, com `sdk.dir=/home/kiri/android-sdk`
- Check: ambiente local e SDK

**Interfaces:**
- Consumes: `ANDROID_HOME=/home/kiri/android-sdk`
- Produces: ambiente capaz de executar `./gradlew assembleDebug` após o scaffold

- [ ] **Step 1: Confirmar componentes faltantes**

Run:
```bash
ls /home/kiri/android-sdk/platforms 2>/dev/null || true
ls /home/kiri/android-sdk/build-tools 2>/dev/null || true
```

Expected: pastas ausentes ou vazias antes da preparação.

- [ ] **Step 2: Instalar componentes mínimos do SDK**

Run:
```bash
yes | /home/kiri/android-sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-36" "build-tools;36.0.0"
```

Expected: pacotes instalados em `/home/kiri/android-sdk`.

- [ ] **Step 3: Criar `local.properties` se necessário**

Content:
```properties
sdk.dir=/home/kiri/android-sdk
```

- [ ] **Step 4: Verificar ADB continua vendo o aparelho**

Run:
```bash
adb devices
```

Expected:
```text
ZF523HV8TN    device
```

---

### Task 2: Scaffold do projeto Android base

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `gradle.properties`
- Create: `app/build.gradle.kts`
- Create: `app/proguard-rules.pro`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/gymfiik/app/MainActivity.kt`
- Create: `app/src/main/java/com/gymfiik/app/GymFiikApplication.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/navigation/AppNavHost.kt`

**Interfaces:**
- Consumes: Android SDK configurado
- Produces: app em branco navegável com Compose e package `com.gymfiik.app`

- [ ] **Step 1: Criar arquivos Gradle**

`settings.gradle.kts`
```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GymFiik"
include(":app")
```

`build.gradle.kts`
```kotlin
plugins {
    id("com.android.application") version "9.4.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
    id("com.google.devtools.ksp") version "2.3.12" apply false
}
```

Nota de execução da Task 2: o ambiente usa Java 27, o que exige Gradle >= 9.8.0 e AGP 9.x. Por isso, o plano executado deve usar AGP 9.4.1, Kotlin embutido do AGP e KSP em vez de kapt.

`gradle.properties`
```properties
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```

`app/build.gradle.kts`
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.gymfiik.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.gymfiik.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.navigation:navigation-compose:2.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.room:room-runtime:2.8.0")
    implementation("androidx.room:room-ktx:2.8.0")
    ksp("androidx.room:room-compiler:2.8.0")
    testImplementation("junit:junit:4.13.2")
}
```

- [ ] **Step 2: Criar manifesto mínimo**

`AndroidManifest.xml`
```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:name=".GymFiikApplication"
        android:label="GymFiik"
        android:theme="@style/Theme.AppCompat.Light.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

- [ ] **Step 3: Criar app Compose mínimo**

`MainActivity.kt`
```kotlin
package com.gymfiik.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.gymfiik.app.ui.navigation.AppNavHost
import com.gymfiik.app.ui.theme.GymFiikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GymFiikTheme {
                AppNavHost()
            }
        }
    }
}
```

- [ ] **Step 4: Compilar o scaffold**

Run:
```bash
./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

---

### Task 3: Modelos de domínio e validações básicas

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/domain/model/Exercise.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutTemplate.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/WorkoutSession.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/BodyMetricEntry.kt`
- Create: `app/src/main/java/com/gymfiik/app/domain/model/ValidationResult.kt`
- Test: `app/src/test/java/com/gymfiik/app/domain/model/ValidationResultTest.kt`

**Interfaces:**
- Consumes: nada das tasks anteriores além do app compilando
- Produces: tipos de domínio usados por repositories, mappers e UI

- [ ] **Step 1: Criar modelos**

```kotlin
data class Exercise(
    val id: Long = 0,
    val name: String,
    val primaryMuscleGroup: String? = null,
    val equipment: String? = null,
    val notes: String? = null,
    val photoUri: String? = null,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
```

```kotlin
data class ValidationResult(val valid: Boolean, val message: String? = null)
```

- [ ] **Step 2: Criar validação básica**

```kotlin
fun validateExerciseInput(name: String): ValidationResult =
    if (name.isBlank()) ValidationResult(false, "Nome do exercício é obrigatório")
    else ValidationResult(true)
```

- [ ] **Step 3: Criar teste que falha**

```kotlin
class ValidationResultTest {
    @Test
    fun exerciseRequiresName() {
        val result = validateExerciseInput("")
        assert(!result.valid)
    }
}
```

Run: `./gradlew testDebugUnitTest --tests "*.ValidationResultTest"`

- [ ] **Step 4: Fazer passar**

Run: `./gradlew testDebugUnitTest`

Expected: PASS

---

### Task 4: Room entities, DAOs e database

**Files:**
- Create: todos os arquivos em `data/local/entities`, `data/local/dao` e `AppDatabase.kt`

**Interfaces:**
- Consumes: modelos de domínio da Task 3
- Produces: persistência local usada pelos repositories

- [ ] **Step 1: Criar entities**

`ExerciseEntity.kt`
```kotlin
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val primaryMuscleGroup: String?,
    val equipment: String?,
    val notes: String?,
    val photoUri: String?,
    val active: Boolean,
    val createdAt: Long
)
```

- [ ] **Step 2: Criar DAOs principais**

`ExerciseDao.kt`
```kotlin
@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE active = 1 ORDER BY name")
    fun observeActiveExercises(): Flow<List<ExerciseEntity>>

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long
}
```

- [ ] **Step 3: Criar database**

`AppDatabase.kt`
```kotlin
@Database(
    entities = [ExerciseEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
}
```

- [ ] **Step 4: Compilar**

Run:
```bash
./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

---

### Task 5: Repositories e mappers

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/repository/ExerciseRepository.kt`
- Create: `app/src/main/java/com/gymfiik/app/repository/WorkoutRepository.kt`
- Create: `app/src/main/java/com/gymfiik/app/repository/BodyMetricsRepository.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/mappers/ExerciseMappers.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/mappers/WorkoutMappers.kt`
- Create: `app/src/main/java/com/gymfiik/app/data/local/mappers/BodyMetricMappers.kt`
- Test: `app/src/test/java/com/gymfiik/app/data/local/mappers/ExerciseMappersTest.kt`

**Interfaces:**
- Consumes: database/entities/DAOs da Task 4 e modelos da Task 3
- Produces: repositories usados pelos ViewModels

- [ ] **Step 1: Criar mappers**

```kotlin
fun ExerciseEntity.toDomain() = Exercise(
    id = id,
    name = name,
    primaryMuscleGroup = primaryMuscleGroup,
    equipment = equipment,
    notes = notes,
    photoUri = photoUri,
    active = active,
    createdAt = createdAt
)
```

- [ ] **Step 2: Teste de mapper**

```kotlin
class ExerciseMappersTest {
    @Test
    fun mapsEntityToDomain() {
        val entity = ExerciseEntity(1, "Supino", null, null, null, null, true, 123L)
        val domain = entity.toDomain()
        assert(domain.name == "Supino")
    }
}
```

- [ ] **Step 3: Criar repository mínimo**

```kotlin
class ExerciseRepository(private val dao: ExerciseDao) {
    fun observeActiveExercises(): Flow<List<Exercise>> =
        dao.observeActiveExercises().map { list -> list.map { it.toDomain() } }
}
```

- [ ] **Step 4: Rodar testes**

Run:
```bash
./gradlew testDebugUnitTest
```

Expected: PASS

---

### Task 6: Fluxo de exercícios com foto

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/media/ExerciseImageStore.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExercisesScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseFormScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/exercises/ExerciseViewModel.kt`
- Modify: `AppNavHost.kt`

**Interfaces:**
- Consumes: `ExerciseRepository`
- Produces: usuário cria, edita, lista e desativa exercícios com foto opcional

- [ ] **Step 1: Criar storage de imagem**

```kotlin
class ExerciseImageStore(private val context: Context) {
    fun copyToInternalStorage(uri: Uri): String
    fun deleteIfExists(path: String)
}
```

- [ ] **Step 2: Criar ViewModel**

```kotlin
class ExerciseViewModel(private val repository: ExerciseRepository) : ViewModel() {
    val exercises = repository.observeActiveExercises()
}
```

- [ ] **Step 3: Criar telas mínimas de lista/formulário**

- lista com estado vazio;
- formulário com nome obrigatório;
- ação câmera/galeria;
- placeholder se imagem não existir.

- [ ] **Step 4: Compilar e instalar no aparelho**

Run:
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Expected: app instala e abre a área de exercícios

---

### Task 7: Fichas de treino

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplatesScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateFormScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/templates/WorkoutTemplateViewModel.kt`
- Modify: `AppNavHost.kt`

**Interfaces:**
- Consumes: `ExerciseRepository`, `WorkoutRepository`
- Produces: usuário cria fichas com exercícios ordenados e alvos de séries/reps

- [ ] **Step 1: Criar fluxo de Ficha**

Regramínima:
- nome obrigatório;
- pelo menos um exercício;
- ordem estável.

- [ ] **Step 2: Criar telas**

- lista de fichas;
- formulário de ficha;
- seleção de exercícios;
- definição de alvo de séries/reps/descanso.

- [ ] **Step 3: Validar no build**

Run:
```bash
./gradlew assembleDebug
```

Expected: BUILD SUCCESSFUL

---

### Task 8: Sessão de treino e histórico

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/session/WorkoutSessionViewModel.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/history/WorkoutHistoryScreen.kt`

**Interfaces:**
- Consumes: `WorkoutRepository`
- Produces: sessão iniciada a partir de ficha e histórico persistido

- [ ] **Step 1: Implementar sessão**

Fluxo:
- escolher ficha;
- iniciar sessão;
- registrar séries;
- finalizar sessão.

- [ ] **Step 2: Implementar histórico**

- listar sessões;
- abrir detalhes básicos da sessão.

- [ ] **Step 3: Validar no aparelho**

Run:
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Expected: treino pode ser executado e consultado no histórico

---

### Task 9: Métricas corporais

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricFormScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/body/BodyMetricsViewModel.kt`
- Test: `app/src/test/java/com/gymfiik/app/repository/BodyMetricsValidationTest.kt`

**Interfaces:**
- Consumes: `BodyMetricsRepository`
- Produces: registros corporais salvos e listados

- [ ] **Step 1: Criar validação**

```kotlin
fun validateBodyMetric(date: Long, hasAnyMetric: Boolean): ValidationResult =
    if (!hasAnyMetric) ValidationResult(false, "Informe pelo menos uma medida ou peso")
    else ValidationResult(true)
```

- [ ] **Step 2: Criar telas**

- formulário de métricas;
- lista histórica.

- [ ] **Step 3: Rodar testes e build**

Run:
```bash
./gradlew testDebugUnitTest assembleDebug
```

Expected: PASS + BUILD SUCCESSFUL

---

### Task 10: Home e aceite no aparelho

**Files:**
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeScreen.kt`
- Create: `app/src/main/java/com/gymfiik/app/ui/screens/home/HomeViewModel.kt`
- Modify: navigation, theme e estados vazios

**Interfaces:**
- Consumes: HomeViewModel com resumo de fichas, último treino e últimas métricas
- Produces: primeira versão navegável pronta para testes manuais

- [ ] **Step 1: Criar Home**

Resumo:
- último treino;
- fichas ativas;
- últimos registros corporais;
- atalho para iniciar treino.

- [ ] **Step 2: Revisão final de UX básica**

- estados vazios;
- mensagens de erro;
- placeholders de imagem.

- [ ] **Step 3: Instalar APK e testar fluxo crítico no aparelho**

Run:
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb devices
```

Checklist manual:
- abrir app;
- criar exercício;
- adicionar foto;
- criar ficha;
- iniciar treino;
- registrar séries;
- finalizar treino;
- ver histórico;
- registrar métrica corporal.

Expected: fluxo completo funcionando no dispositivo físico
