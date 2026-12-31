package com.gymfiik.app

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.gymfiik.app.data.backup.AutoBackupPreferences
import com.gymfiik.app.data.backup.AutoBackupScheduler
import com.gymfiik.app.data.backup.BackupManager
import com.gymfiik.app.data.backup.BackupPasswordVault
import com.gymfiik.app.data.backup.BackupShareStore
import com.gymfiik.app.data.backup.WorkManagerAutoBackupScheduler
import com.gymfiik.app.data.local.AppDatabase
import com.gymfiik.app.data.local.DatabaseEncryption
import com.gymfiik.app.data.local.MIGRATION_3_4
import com.gymfiik.app.data.local.MIGRATION_4_5
import com.gymfiik.app.data.local.MIGRATION_5_6
import com.gymfiik.app.data.local.MIGRATION_6_7
import com.gymfiik.app.data.local.MIGRATION_7_8
import com.gymfiik.app.data.local.MIGRATION_8_9
import com.gymfiik.app.data.local.MIGRATION_9_10
import com.gymfiik.app.data.local.MIGRATION_10_11
import com.gymfiik.app.data.local.MIGRATION_11_12
import com.gymfiik.app.data.local.DatabaseKeyStore
import com.gymfiik.app.data.reminder.ReminderNotifier
import com.gymfiik.app.data.reminder.ReminderScheduler
import com.gymfiik.app.data.seed.CATALOG_EXPANSION_MIGRATION
import com.gymfiik.app.data.seed.CATALOG_SEED_MIGRATION
import com.gymfiik.app.data.seed.CatalogSeedCallback
import com.gymfiik.app.media.ExerciseImageStore
import com.gymfiik.app.media.ProfileImageStore
import com.gymfiik.app.repository.BodyMetricsRepository
import com.gymfiik.app.repository.ExerciseRepository
import com.gymfiik.app.repository.SettingsRepository
import com.gymfiik.app.repository.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

class GymFiikApplication : Application() {
    lateinit var container: AppContainer
        private set

    // Locale do app no contexto da Application (Toasts e logs seguem
    // o idioma salvo; o espelho síncrono é lido antes de qualquer
    // coroutine, por isso vive em SharedPreferences — ver GymLocale).
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(GymLocale.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        seedLocaleMirror()
        ReminderNotifier.ensureChannels(this)
        // Cache housekeeping for the FileProvider share directory: drop
        // copies from previous sessions without blocking the main thread.
        container.applicationScope.launch {
            container.backupShareStore.prune()
            container.exerciseImageStore.pruneCaptureStaging()
            val settings = container.settingsRepository
            settings.ensureFirstLaunchAt(System.currentTimeMillis())
            ReminderScheduler.sync(
                context = this@GymFiikApplication,
                workoutRemindersEnabled = settings.workoutRemindersEnabled.first(),
                backupReminderEnabled = settings.backupReminderEnabled.first(),
            )
        }
    }

    /**
     * Quem escolheu o idioma na 0.1.19 só tem a escolha no DataStore;
     * o espelho de [GymLocale] é lido no `attachBaseContext` (síncrono),
     * então sincronizá-lo uma única vez aqui quando estiver faltando.
     */
    private fun seedLocaleMirror() {
        if (GymLocale.stored(this) != null) return
        val choice = runCatching {
            kotlinx.coroutines.runBlocking {
                container.settingsRepository.appLanguage.first()
            }
        }.getOrNull() ?: return
        GymLocale.save(this, choice)
    }}

/**
 * Minimal manual dependency container: without a DI framework, it is the
 * single place where the Room database, repositories and image storage are
 * constructed, so every ViewModel factory shares the same instances
 * (mandatory for Room, which must be a process-wide singleton).
 */
class AppContainer(
    context: Context,
    private val databaseName: String = DATABASE_NAME,
) {
    private val appContext = context.applicationContext

    /** Application-owned IO scope for housekeeping that outlives a ViewModel. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val databaseKeyStore: DatabaseKeyStore by lazy {
        DatabaseKeyStore(appContext)
    }

    private val databaseLazy = lazy {
        // SQLCipher needs its JNI library before the first database call.
        DatabaseEncryption.loadLibrary()
        val passphrase = databaseKeyStore.passphrase()
        // Upgrade path: an existing plaintext `gymfiik.db` is converted to
        // SQLCipher before Room opens it. Fresh installs skip this.
        DatabaseEncryption.migrateIfNeeded(appContext, databaseName, passphrase)

        val database = Room.databaseBuilder(appContext, AppDatabase::class.java, databaseName)
            // Exercícios e fichas iniciais: banco novo nasce com o seed
            // (CatalogSeedCallback), banco existente recebe nas
            // migrações 1 -> 2 (seed), 2 -> 3 (ampliação), 3 -> 4 (nome
            // da ficha na sessão), 4 -> 5 (14 áreas musculares), 5 -> 6
            // (ordem das fichas e exercícios personalizados) e 7 -> 8
            // (dias da semana de repetição de cada ficha).
            // Todas usam a mesma rotina idempotente. No release,
            // BuildConfig.SEED_WORKOUT_TEMPLATES fica false e só o
            // catálogo é semeado — sem fichas de exemplo.
            .addCallback(CatalogSeedCallback())
            .addMigrations(
                CATALOG_SEED_MIGRATION,
                CATALOG_EXPANSION_MIGRATION,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
            )
            .openHelperFactory(SupportOpenHelperFactory(passphrase))
            .build()
        try {
            // Building Room does not touch the physical SQLCipher file. Force
            // the actual open/migration here so the recovery gate sees a bad
            // passphrase or incompatible schema before any screen uses a DAO.
            database.openHelper.writableDatabase.query("SELECT 1").close()
            database
        } catch (t: Throwable) {
            runCatching { database.close() }
            throw t
        }
    }

    val database: AppDatabase get() = databaseLazy.value

    /**
     * Last-resort recovery for an unreadable Keystore key: archives the
     * encrypted database (never deletes it) and rotates the key material,
     * so the next access to [database] creates a fresh empty database that
     * can receive a `.gfk` backup.
     *
     * Must only be called after the database failed to open; the archived
     * bytes stay under `filesDir/database_recovery`.
     */
    @Synchronized
    fun prepareBackupRestoreAfterFailure(resetKeyMaterial: Boolean): File? {
        check(!databaseLazy.isInitialized()) {
            "O banco atual está aberto; a recuperação não pode substituí-lo."
        }
        val archived = DatabaseEncryption.archiveUnreadableDatabase(appContext, databaseName)
        if (resetKeyMaterial) databaseKeyStore.resetKeyMaterial()
        return archived
    }

    val exerciseRepository: ExerciseRepository by lazy {
        ExerciseRepository(database.exerciseDao(), exerciseImageStore::deleteManaged)
    }

    val workoutRepository: WorkoutRepository by lazy {
        WorkoutRepository(
            templateDao = database.workoutTemplateDao(),
            sessionDao = database.workoutSessionDao(),
            database = database,
            settingsRepository = settingsRepository,
        )
    }

    val bodyMetricsRepository: BodyMetricsRepository by lazy {
        BodyMetricsRepository(database.bodyMetricDao())
    }

    val exerciseImageStore: ExerciseImageStore by lazy {
        ExerciseImageStore(appContext)
    }

    val profileImageStore: ProfileImageStore by lazy { ProfileImageStore(appContext) }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    val backupShareStore: BackupShareStore by lazy {
        BackupShareStore(File(appContext.cacheDir, "backup_share"))
    }

    val backupManager: BackupManager by lazy {
        BackupManager(
            database = database,
            imageStore = exerciseImageStore,
            settingsRepository = settingsRepository,
            profileImageStore = profileImageStore,
        )
    }

    /** Configuração e histórico do backup automático no Drive. */
    val autoBackupPreferences: AutoBackupPreferences by lazy {
        AutoBackupPreferences(appContext)
    }

    /** Senha do backup automático, cifrada com chave do Android Keystore. */
    val backupPasswordVault: BackupPasswordVault by lazy {
        BackupPasswordVault(appContext)
    }

    /** Agendamento periódico/pontual via WorkManager. */
    val autoBackupScheduler: AutoBackupScheduler by lazy {
        WorkManagerAutoBackupScheduler(appContext)
    }

    /** Tarefas diárias com XP e registro de água. */
    val dailyRepository: com.gymfiik.app.repository.DailyRepository by lazy {
        com.gymfiik.app.repository.DailyRepository(
            dailyDao = database.dailyDao(),
            database = database,
            workoutRepository = workoutRepository,
            settingsRepository = settingsRepository,
        )
    }

    /** Desafios pessoais, marcos pagos e baú semanal. */
    val challengeRepository: com.gymfiik.app.repository.ChallengeRepository by lazy {
        com.gymfiik.app.repository.ChallengeRepository(
            challengeDao = database.challengeDao(),
            database = database,
            workoutRepository = workoutRepository,
            dailyRepository = dailyRepository,
        )
    }

    /** Verificação de novas versões nas releases do GitHub. */
    val updateManager: com.gymfiik.app.data.update.UpdateManager by lazy {
        com.gymfiik.app.data.update.UpdateManager(
            store = settingsRepository,
            checker = com.gymfiik.app.data.update.GitHubUpdateChecker(),
            scope = applicationScope,
        )
    }

    private companion object {
        const val DATABASE_NAME = "gymfiik.db"
    }
}
