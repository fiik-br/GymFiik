package com.gymfiik.app.data.backup

import android.net.Uri
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Process-local hand-off of the latest `.gfk` shared by another app. */
object BackupIntake {

    private val pendingUri = AtomicReference<Uri?>()
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    /** Publishes the newest share and wakes navigation and an open backup screen. */
    fun offer(uri: Uri) {
        pendingUri.set(uri)
        _revision.update { it + 1 }
    }

    fun hasPending(): Boolean = pendingUri.get() != null

    /** Atomically returns and clears the pending share, if any. */
    fun consumePending(): Uri? = pendingUri.getAndSet(null)
}
