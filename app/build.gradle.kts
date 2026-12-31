import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}

android {
    namespace = "com.gymfiik.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.gymfiik.app"
        minSdk = 26
        targetSdk = 37
        // ABIs definidas por build type: o release leva só ARM (aparelhos
        // reais) para não carregar ~4,2 MB de SQLCipher só de emuladores;
        // debug/releaseTest mantêm x86/x86_64 para rodar em emulador.
        versionCode = 30
        versionName = "0.1.29"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Debug e testes ganham as fichas de exemplo; o release comeca
        // limpo, apenas com o catalogo de exercicios. O valor e trocado
        // nos build types abaixo.
        buildConfigField("boolean", "SEED_WORKOUT_TEMPLATES", "true")
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }

    sourceSets {
        getByName("androidTest") {
            assets.srcDir("schemas")
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Emuladores também precisam rodar o app de desenvolvimento.
            ndk {
                abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            }
        }
        release {
            // Só aparelhos reais: ARM 32 e 64 bits. Sem x86/x86_64, o APK
            // publicado fica cerca de 4,2 MB menor (SQLCipher nativo).
            ndk {
                abiFilters += listOf("armeabi-v7a", "arm64-v8a")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            // Instalacao final comeca sem fichas de exemplo: o usuario
            // cria os proprios treinos. O catalogo de exercicios continua.
            buildConfigField("boolean", "SEED_WORKOUT_TEMPLATES", "false")
            signingConfig = if (keystorePropertiesFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                null
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }

        // Instrumented coverage for the same R8 shrinking/optimization
        // pipeline as release. Obfuscation stays off here only because the
        // test APK references app classes by their original names; the
        // production release still obfuscates. The debug signing config is
        // scoped to this test-only type, so `release` keeps the private
        // production signing config.
        create("releaseTest") {
            initWith(getByName("release"))
            // A instrumentacao exercita o fluxo com as fichas de exemplo,
            // como no debug; o artefato de producao e que sai sem elas.
            buildConfigField("boolean", "SEED_WORKOUT_TEMPLATES", "true")
            ndk {
                abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            }
            proguardFiles("proguard-test-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    testBuildType = "releaseTest"

    lint {
        // Erros de lint quebram o build; avisos continuam no relatório.
        abortOnError = true
        // Heurística de plural: várias strings combinam mais de uma
        // quantidade (ex.: contagens de backup) e os casos de um/muitos
        // usam pares _one/_many explícitos com paridade nos 7 locales.
        disable.add("PluralsCandidate")
        // x86/x86_64 são removidos só do APK release de propósito para
        // reduzir o tamanho do SQLCipher nativo (~4,2 MB); debug mantém.
        disable.add("ChromeOsAbiSupport")
    }

    bundle {
        language {
            // Troca de idioma interna (GymLocale): o bundle precisa
            // carregar todos os locales, sem split por idioma.
            enableSplit = false
        }
    }

    packaging {
        jniLibs {
            // Libs nativas armazenadas (não comprimidas) e alinhadas a
            // 16 KB: requisito de aparelhos com páginas de 16 KB.
            useLegacyPackaging = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// room-migration 2.8.0 desserializa schemas com serialization 1.8.1,
// enquanto uma constraint do room-runtime fixa 1.7.3. O alinhamento é
// restrito aos APKs de teste; o release de produção não recebe a biblioteca.
configurations.matching { it.name.contains("AndroidTest", ignoreCase = true) }.all {
    resolutionStrategy.force(
        "org.jetbrains.kotlinx:kotlinx-serialization-bom:1.8.1",
        "org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1",
        "org.jetbrains.kotlinx:kotlinx-serialization-core-jvm:1.8.1",
        "org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1",
        "org.jetbrains.kotlinx:kotlinx-serialization-json-jvm:1.8.1",
    )
}

// `testBuildType` seleciona o build type dos testes instrumentados, mas os
// testes unitários continuam no debug (sem R8, ciclo mais rápido).
// O APK de instrumentação é minificado junto com o build testado; as
// mesmas regras de teste são aplicadas a ele para que o R8 conheça as
// anotações opcionais do androidx.test e preserve os nomes das classes.
androidComponents {
    beforeVariants(selector().withBuildType("debug")) { variant ->
        (variant as com.android.build.api.variant.HasUnitTestBuilder).enableUnitTest = true
    }
    beforeVariants(selector().withBuildType("releaseTest")) { variant ->
        (variant as com.android.build.api.variant.HasUnitTestBuilder).enableUnitTest = false
    }

    onVariants(selector().withBuildType("releaseTest")) { variant ->
        variant.androidTest?.proguardFiles?.add(
            layout.projectDirectory.file("proguard-test-rules.pro")
        )
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.biometric:biometric:1.4.0")
    implementation("androidx.fragment:fragment:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    implementation("androidx.room:room-ktx:2.8.5")
    implementation("androidx.sqlite:sqlite:2.7.1")
    implementation("net.zetetic:sqlcipher-android:4.22.0")
    ksp("androidx.room:room-compiler:2.8.5")
    testImplementation("junit:junit:4.13.2")
    // Real org.json for JVM unit tests (runtime uses the Android built-in)
    testImplementation("org.json:json:20261213")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.room:room-testing:2.8.5")
}
