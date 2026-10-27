package com.gymfiik.app

import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.gymfiik.app.data.backup.BackupIntake
import com.gymfiik.app.security.AppLockViewModel
import com.gymfiik.app.ui.components.LavaBackground
import com.gymfiik.app.ui.navigation.AppNavHost
import com.gymfiik.app.ui.screens.lock.AppLockScreen
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.GymFiikTheme

class MainActivity : FragmentActivity() {

    private val appLockViewModel: AppLockViewModel by viewModels()

    private val keyguardManager: KeyguardManager by lazy {
        getSystemService(KeyguardManager::class.java)
    }

    private lateinit var biometricPrompt: BiometricPrompt

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Covers the whole Compose surface (including the lock screen) and
        // keeps the recents thumbnail from exposing training/health data.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        handleSharedBackup(intent)

        // Without a secure lock screen there is no credential to verify
        // against, so the app stays usable (and the risk is documented).
        if (keyguardManager.isDeviceSecure) {
            appLockViewModel.enableLock()
        }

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
            val accentArgb by container.settingsRepository.accentArgb
                .collectAsState(initial = AccentOptions.CYAN.argb)
            val isLocked by appLockViewModel.isLocked.collectAsState()
            val unlocking by appLockViewModel.authenticationInProgress.collectAsState()

            GymFiikTheme(accentColor = AccentOptions.resolve(accentArgb).color) {
                LavaBackground {
                    if (isLocked) {
                        LaunchedEffect(Unit) {
                            if (appLockViewModel.consumeAutoPrompt()) {
                                showUnlockPrompt()
                            }
                        }
                        AppLockScreen(
                            onUnlock = ::showUnlockPrompt,
                            unlocking = unlocking,
                        )
                    } else {
                        AppNavHost(openBackupOnStart = BackupIntake.pendingUri != null)
                    }
                }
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

    /** A `.gfk` shared by another app lands directly on the backup screen. */
    private fun handleSharedBackup(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        // The manifest filter is not enough: an explicit intent can set
        // any type/scheme. Only the exact backup type and a content://
        // stream are accepted; the file header/password are checked later.
        if (intent.type != BACKUP_MIME_TYPE) return
        @Suppress("DEPRECATION")
        val stream: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        if (stream?.scheme == "content") BackupIntake.pendingUri = stream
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
            Log.e(TAG, "Falha ao exibir o prompt de desbloqueio", e)
            appLockViewModel.onAuthenticationFinished()
        }
    }

    private companion object {
        const val TAG = "AppLock"
        const val BACKUP_MIME_TYPE = "application/octet-stream"
    }
}
