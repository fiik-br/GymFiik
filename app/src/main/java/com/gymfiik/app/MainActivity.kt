package com.gymfiik.app

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle as collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.gymfiik.app.R
import com.gymfiik.app.data.backup.BackupIntake
import com.gymfiik.app.data.local.DatabaseKeyException
import com.gymfiik.app.security.AppLockViewModel
import com.gymfiik.app.release.ReleaseNotesGate
import com.gymfiik.app.ui.onboarding.OnboardingGate
import com.gymfiik.app.ui.components.LavaBackground
import com.gymfiik.app.ui.navigation.AppNavHost
import com.gymfiik.app.ui.util.GymLog
import com.gymfiik.app.ui.screens.lock.AppLockScreen
import com.gymfiik.app.ui.screens.recovery.DatabaseLoadingScreen
import com.gymfiik.app.ui.screens.recovery.DatabaseRecoveryScreen
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.AppLanguage
import com.gymfiik.app.ui.theme.GymFiikTheme
import com.gymfiik.app.ui.theme.LocalizedApp
import com.gymfiik.app.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : FragmentActivity() {

    // Locale do app aplicado ao contexto da Activity: `stringResource`,
    // diálogos e pickers do sistema seguem o idioma salvo (e o reinício
    // de idioma recarrega com o novo locale).
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(GymLocale.wrap(newBase))
    }

    private val appLockViewModel: AppLockViewModel by viewModels()

    private val keyguardManager: KeyguardManager by lazy {
        getSystemService(KeyguardManager::class.java)
    }

    private lateinit var biometricPrompt: BiometricPrompt

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleSharedBackup(intent)

        biometricPrompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult,
                ) {
                    appLockViewModel.onAuthenticationSucceeded()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Cancellation, lockout or unavailable hardware: the lock
                    // screen stays up with a retry button.
                    appLockViewModel.onAuthenticationFinished()
                }

                override fun onAuthenticationFailed() {
                    // Wrong finger/face; the system prompt stays open.
                }
            },
        )

        setContent {
            val container = (application as GymFiikApplication).container
            var privacyReady by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                val privacy = withContext(Dispatchers.IO) {
                    container.settingsRepository.privacySnapshot()
                }
                if (privacy.blockScreenCapture) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                if (privacy.blockOnLaunch && keyguardManager.isDeviceSecure) {
                    appLockViewModel.enableLock()
                }
                privacyReady = true
            }
            val accentArgb by container.settingsRepository.accentArgb
                .collectAsState(initialValue = AccentOptions.GRAFITE.argb)
            val themeMode by container.settingsRepository.themeMode
                .collectAsState(initialValue = ThemeMode.LIGHT)
            val appLanguage by container.settingsRepository.appLanguage
                .collectAsState(initialValue = AppLanguage.AUTO)
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val isLocked by appLockViewModel.isLocked.collectAsState()
            val unlocking by appLockViewModel.authenticationInProgress.collectAsState()

            // Aviso de reinício: ao trocar o idioma, a escolha já está no
            // DataStore; o botão reinicia a atividade e o app volta já no
            // novo locale.
            var pendingLanguage by remember { mutableStateOf<AppLanguage?>(null) }

            var databaseGate by remember { mutableStateOf<DatabaseGate>(DatabaseGate.Loading) }
            var openAttempt by remember { mutableIntStateOf(0) }
            var openBackupOnStart by remember { mutableStateOf(false) }
            var restoringBackup by remember { mutableStateOf(false) }
            var restoreError by remember { mutableStateOf<String?>(null) }
            val scope = rememberCoroutineScope()

            // Opening the database is what unwraps the Keystore passphrase.
            // It runs off the main thread and is retried explicitly, so a
            // broken key reaches the recovery screen instead of killing the
            // app on first access.
            LaunchedEffect(privacyReady, isLocked, openAttempt) {
                if (!privacyReady || isLocked) return@LaunchedEffect
                databaseGate = DatabaseGate.Loading
                databaseGate = withContext(Dispatchers.IO) {
                    runCatching { container.database }
                        .fold(
                            onSuccess = { DatabaseGate.Ready },
                            onFailure = { DatabaseGate.Failed(it) },
                        )
                }
            }

            LocalizedApp(language = appLanguage) {
            GymFiikTheme(darkTheme = darkTheme, accentColor = AccentOptions.resolve(accentArgb).color) {
                LavaBackground {
                    when {
                        !privacyReady -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }

                        isLocked -> {
                            LaunchedEffect(Unit) {
                                if (appLockViewModel.consumeAutoPrompt()) {
                                    showUnlockPrompt()
                                }
                            }
                            AppLockScreen(
                                onUnlock = ::showUnlockPrompt,
                                unlocking = unlocking,
                            )
                        }

                        databaseGate is DatabaseGate.Loading -> DatabaseLoadingScreen()

                        databaseGate is DatabaseGate.Failed -> {
                            val failure = (databaseGate as DatabaseGate.Failed).error
                            DatabaseRecoveryScreen(
                                keyFailure = failure.isKeyFailure(),
                                restoring = restoringBackup,
                                restoreError = restoreError,
                                onRetry = {
                                    restoreError = null
                                    openAttempt++
                                },
                                onRestoreBackup = {
                                    if (!restoringBackup) {
                                        restoringBackup = true
                                        restoreError = null
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                runCatching {
                                                    container.prepareBackupRestoreAfterFailure(
                                                        resetKeyMaterial = failure.isKeyFailure(),
                                                    )
                                                }
                                            }
                                            restoringBackup = false
                                            result.fold(
                                                onSuccess = {
                                                    openBackupOnStart = true
                                                    openAttempt++
                                                },
                                                onFailure = {
                                                    GymLog.e(this@MainActivity, TAG, R.string.log_restore_prepare, "Falha ao preparar a restauração", it)
                                                    restoreError = "Não foi possível preparar a " +
                                                        "restauração. Seus dados continuam no aparelho."
                                                },
                                            )
                                        }
                                    }
                                },
                            )
                        }

                        else -> OnboardingGate(
                            repository = container.settingsRepository,
                            onLanguageChange = { pendingLanguage = it },
                        ) {
                            ReleaseNotesGate(
                                repository = container.settingsRepository,
                                isUpgrade = remember { isAppUpgrade() },
                            ) {
                                com.gymfiik.app.ui.update.UpdateGate {
                                    AppNavHost(
                                        openBackupOnStart = openBackupOnStart || BackupIntake.hasPending(),
                                        onLanguageChange = { pendingLanguage = it },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            pendingLanguage?.let { language ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { pendingLanguage = null },
                    title = { Text(stringResource(R.string.language_restart_title)) },
                    text = { Text(stringResource(R.string.language_restart_desc)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pendingLanguage = null
                                // Espelho síncrono antes do recreate: o
                                // attachBaseContext da nova Activity lê este
                                // valor (a coroutine do ViewModel pode ainda
                                // não ter concluído a gravação no DataStore).
                                GymLocale.save(this@MainActivity, language)
                                GymActivity.restartForLanguageChange(this@MainActivity)
                            },
                        ) { Text(stringResource(R.string.language_restart_now)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingLanguage = null }) {
                            Text(stringResource(R.string.language_restart_later))
                        }
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appLockViewModel.onForegrounded()
    }

    override fun onStop() {
        appLockViewModel.onBackgrounded()
        super.onStop()
    }

    override fun onDestroy() {
        if (::biometricPrompt.isInitialized) {
            biometricPrompt.cancelAuthentication()
        }
        // A rotation recreates the activity while the prompt is attached to
        // the old one; do not leave the retry button disabled forever.
        if (isChangingConfigurations) {
            appLockViewModel.onAuthenticationFinished()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSharedBackup(intent)
    }

    private fun isAppUpgrade(): Boolean {
        val info = packageManager.getPackageInfo(packageName, 0)
        return info.lastUpdateTime > info.firstInstallTime
    }

    /** A `.gfk` shared by another app lands directly on the backup screen. */
    private fun handleSharedBackup(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        // The manifest filter is not enough: an explicit intent can set
        // any type/scheme. Only the exact backup type and a content://
        // stream are accepted; the file header/password are checked later.
        if (intent.type != BACKUP_MIME_TYPE) return
        @Suppress("DEPRECATION")
        val stream: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        if (stream?.scheme == "content") BackupIntake.offer(stream)
    }

    /**
     * Prompts for biometrics with the device credential (PIN/pattern/password)
     * as fallback. The combined authenticator set is only supported natively
     * on API 30+; on API 26–29 the deprecated flag provides the same flow.
     */
    private fun showUnlockPrompt() {
        if (appLockViewModel.authenticationInProgress.value) return
        if (!keyguardManager.isDeviceSecure) {
            // No credential exists, so there is nothing to authenticate
            // against; never trap the user behind an impossible gate.
            appLockViewModel.onAuthenticationSucceeded()
            return
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("GymFiik bloqueado")
            .setSubtitle("Confirme sua identidade para continuar")
            .setConfirmationRequired(false)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                } else {
                    @Suppress("DEPRECATION")
                    setDeviceCredentialAllowed(true)
                }
            }
            .build()

        appLockViewModel.onAuthenticationStarted()
        try {
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            GymLog.e(this@MainActivity, TAG, R.string.log_unlock_prompt, "Falha ao exibir o prompt de desbloqueio", e)
            appLockViewModel.onAuthenticationFinished()
        }
    }

    private sealed interface DatabaseGate {
        data object Loading : DatabaseGate
        data object Ready : DatabaseGate
        data class Failed(val error: Throwable) : DatabaseGate
    }

    private companion object {
        const val TAG = "AppLock"
        const val BACKUP_MIME_TYPE = "application/octet-stream"
    }
}

/** True for the specific "Keystore key cannot unwrap the passphrase" case. */
private fun Throwable.isKeyFailure(): Boolean =
    generateSequence(this) { it.cause }.any { it is DatabaseKeyException }
