# Regras exclusivas do build type `releaseTest`.
#
# O objetivo é exercitar o mesmo pipeline de shrinking/otimização do
# release em testes instrumentados. A ofuscação é desligada porque o APK
# de teste é compilado contra os nomes originais das classes do app; o
# release de produção continua ofuscando normalmente.
-dontobfuscate

# Anotações opcionais do androidx.test não estão no classpath do APK de
# teste; não afetam a execução.
-dontwarn com.google.errorprone.annotations.CanIgnoreReturnValue
-dontwarn com.google.errorprone.annotations.MustBeClosed

# O AndroidJUnitRunner chama estes métodos no processo do app. Sem a regra,
# o R8 do app remove o método e a instrumentação falha com NoSuchMethodError.
-keep class androidx.tracing.Trace { *; }
# O APK de teste depende da stdlib empacotada no app; o shrink do app não
# pode remover classes que só o runner usa (ex.: LazyKt).
-keep class kotlin.** { *; }
# `Room.inMemoryDatabaseBuilder` é usado pelo teste de backup; o R8 do app
# inlina as chamadas do app e removeria a fachada inteira.
-keep class androidx.room.** { *; }
-keep class androidx.arch.core.** { *; }
-keep class androidx.sqlite.** { *; }
-keep class androidx.lifecycle.ViewModelStore { *; }
-keep class androidx.lifecycle.ViewModelKt { *; }
# O teste usa runBlocking; o app só usa launch/withContext e o R8 pode
# remover os entry points não usados.
-keep class kotlinx.coroutines.** { *; }
# MigrationTestHelper desserializa os schemas exportados pelo Room.
-keep class kotlinx.serialization.** { *; }

# Contrato direto dos testes instrumentados: preserva as classes e os
# membros que o APK de teste referencia, mesmo quando o app não os usa ou
# o R8 os inlina. O release de produção não usa estas regras.
-keep class com.gymfiik.app.AppContainer { *; }
-keep class com.gymfiik.app.data.backup.** { *; }
-keep class com.gymfiik.app.data.update.** { *; }
-keep class com.gymfiik.app.domain.model.** { *; }
-keep class com.gymfiik.app.data.local.AppDatabase { *; }
-keep class com.gymfiik.app.data.local.DatabaseMigrationsKt { *; }
-keep class com.gymfiik.app.data.local.DatabaseEncryption { *; }
-keep class com.gymfiik.app.data.local.DatabaseKeyException { *; }
-keep class com.gymfiik.app.data.local.DatabaseKeyStore { *; }
-keep class com.gymfiik.app.data.local.dao.** { *; }
-keep class com.gymfiik.app.data.local.entities.** { *; }
-keep class com.gymfiik.app.data.seed.** { *; }
-keep class com.gymfiik.app.media.ExerciseImageStore { *; }
-keep class com.gymfiik.app.media.ProfileImageStore { *; }
-keep class com.gymfiik.app.media.ProfileImageKind { *; }
-keep class com.gymfiik.app.repository.ExerciseRepository { *; }
-keep class com.gymfiik.app.repository.PrivacySettings { *; }
-keep class com.gymfiik.app.repository.SettingsRepository { *; }
-keep class com.gymfiik.app.repository.WorkoutRepository { *; }
-keep class com.gymfiik.app.ui.screens.exercises.** { *; }
-keep class com.gymfiik.app.ui.screens.home.** { *; }
-keep class com.gymfiik.app.ui.screens.tabs.** { *; }
-keep class com.gymfiik.app.ui.theme.AccentOptions { *; }
