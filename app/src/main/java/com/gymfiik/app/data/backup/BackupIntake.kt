package com.gymfiik.app.data.backup

import android.net.Uri

/**
 * Hand-off point for a backup document received from another app
 * (ACTION_SEND share sheet: WhatsApp, e-mail, Drive). MainActivity
 * parks the shared [Uri] here; the backup screen consumes it once and
 * runs the normal import flow — read bytes, ask the password,
 * confirm, replace-all restore.
 */
object BackupIntake {

    @Volatile
    var pendingUri: Uri? = null

    /** Returns and clears the pending share, if any. */
    fun consumePending(): Uri? {
        val uri = pendingUri
        pendingUri = null
        return uri
    }
}
