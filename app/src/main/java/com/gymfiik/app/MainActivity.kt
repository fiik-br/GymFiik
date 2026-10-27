package com.gymfiik.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.gymfiik.app.data.backup.BackupIntake
import com.gymfiik.app.ui.components.LavaBackground
import com.gymfiik.app.ui.navigation.AppNavHost
import com.gymfiik.app.ui.theme.AccentOptions
import com.gymfiik.app.ui.theme.GymFiikTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleSharedBackup(intent)
        setContent {
            val container = (application as GymFiikApplication).container
            val accentArgb by container.settingsRepository.accentArgb
                .collectAsState(initial = AccentOptions.CYAN.argb)
            GymFiikTheme(accentColor = AccentOptions.resolve(accentArgb).color) {
                LavaBackground {
                    AppNavHost(openBackupOnStart = BackupIntake.pendingUri != null)
                }
            }
        }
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

    private companion object {
        const val BACKUP_MIME_TYPE = "application/octet-stream"
    }
}
