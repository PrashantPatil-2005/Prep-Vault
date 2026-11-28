package com.prashant.prepvault.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.notify.DeepLink
import com.prashant.prepvault.notify.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Automatic daily backup into a folder the user picked. Offline, no extra permissions. */
class AutoBackup(
    private val context: Context,
    private val store: AutoBackupStore,
    private val manager: BackupManager,
) {
    val settings get() = store.settings

    /** Idempotent: one daily job while enabled and a folder is set, none otherwise. */
    fun sync() {
        val work = WorkManager.getInstance(context)
        val s = store.current
        if (s.enabled && s.folderUri != null) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS).build()
            // KEEP: opening the app never resets the daily cycle.
            work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        } else {
            work.cancelUniqueWork(WORK_NAME)
        }
    }

    fun setEnabled(enabled: Boolean) {
        store.update { it.copy(enabled = enabled, status = it.status.copy(notified = false)) }
        sync()
    }

    /** Takes persistent access to [tree], releases the previous folder and clears old errors. */
    fun setFolder(tree: Uri) {
        val resolver = context.contentResolver
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        resolver.takePersistableUriPermission(tree, flags)
        store.current.folderUri?.toUri()?.takeIf { it != tree }?.let { old ->
            runCatching { resolver.releasePersistableUriPermission(old, flags) }
        }
        store.update {
            it.copy(folderUri = tree.toString(), status = AutoBackupStatus(lastSuccessAt = it.status.lastSuccessAt))
        }
        sync()
    }

    fun folderLabel(uri: String): String =
        runCatching { AutoBackupFiles.folderLabel(DocumentsContract.getTreeDocumentId(uri.toUri())) }
            .getOrDefault("Chosen folder")

    /** Shows "access lost" in Settings as soon as it is opened, without waiting for the next run. */
    fun checkAccess() {
        val uri = store.current.folderUri ?: return
        if (!hasAccess(uri.toUri())) store.update { it.copy(status = it.status.failed(ACCESS_LOST)) }
    }

    /**
     * Writes one backup now. Waits for a running import or export to finish first.
     * Returns null on success, otherwise the message also stored for Settings.
     * [notifyOnFailure] is true for background runs only.
     */
    suspend fun run(notifyOnFailure: Boolean): String? = withContext(Dispatchers.IO) {
        manager.lock.withLock {
            val error = try {
                val uri = store.current.folderUri?.toUri()
                when {
                    uri == null -> "No folder chosen"
                    !hasAccess(uri) -> ACCESS_LOST
                    else -> {
                        val now = System.currentTimeMillis()
                        AutoBackupFiles.writeAndPrune(
                            SafBackupFolder(context.contentResolver, uri),
                            AutoBackupFiles.fileName(now),
                            manager.snapshotJson(),
                        )
                        store.update { it.copy(status = it.status.succeeded(now)) }
                        null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Couldn't write to the folder (${e.message ?: e.javaClass.simpleName})"
            }
            if (error != null) {
                store.update { it.copy(status = it.status.failed(error)) }
                if (notifyOnFailure) notifyOnce(error)
            }
            error
        }
    }

    private fun notifyOnce(error: String) {
        // If notifications are blocked, stay "not notified" so it can be posted later.
        if (!store.current.status.needsNotification || !NotificationHelper.canPost(context)) return
        NotificationHelper.post(
            context,
            NotificationHelper.ID_BACKUP,
            NotificationHelper.CHANNEL_BACKUP,
            title = "Auto backup failed",
            text = error,
            link = DeepLink(DeepLink.SETTINGS),
        )
        store.update { it.copy(status = it.status.copy(notified = true)) }
    }

    private fun hasAccess(tree: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission }

    companion object {
        const val WORK_NAME = "auto_backup"
        const val ACCESS_LOST = "Folder access lost. Choose the folder again."
    }
}

/** Daily run. Always succeeds from WorkManager's point of view: no retry loop, try again tomorrow. */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val backup = (applicationContext as PrepVaultApp).container.autoBackup
        if (backup.settings.value.enabled) backup.run(notifyOnFailure = true)
        return Result.success()
    }
}
