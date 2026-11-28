package com.prashant.prepvault.backup

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Pure auto-backup rules (no Android), so they can be unit-tested.
 */

/** Held by import, manual export and auto backup so they never overlap. */
class BackupLock {
    private val mutex = Mutex()
    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }
}

data class FolderEntry(val id: String, val name: String, val isDirectory: Boolean = false)

/** The few folder operations auto backup needs. */
interface BackupFolder {
    /** Creates an empty file and returns its id. */
    fun create(name: String): String
    fun write(id: String, text: String)
    fun list(): List<FolderEntry>
    fun delete(id: String)
}

object AutoBackupFiles {
    /** Only files starting with this are ever deleted by the app. */
    const val PREFIX = "prepvault-auto-"
    const val KEEP = 7

    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)

    /** prepvault-auto-20261128-090000.json: sorts by name in time order. */
    fun fileName(now: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        PREFIX + Instant.ofEpochMilli(now).atZone(zone).format(stamp) + ".json"

    fun isOurs(entry: FolderEntry): Boolean = !entry.isDirectory && entry.name.startsWith(PREFIX)

    /**
     * Which entries to delete so that [KEEP] of our files remain. [justWrittenId] is always kept,
     * even if the clock moved backwards. Other files and folders are never returned.
     */
    fun toDelete(entries: List<FolderEntry>, justWrittenId: String): List<FolderEntry> =
        entries.filter { isOurs(it) && it.id != justWrittenId }
            .sortedByDescending { it.name }
            .drop(KEEP - 1)

    /**
     * Writes one backup and then prunes. If writing fails the partial file is removed, nothing
     * else is deleted and the error is thrown. A failed delete during pruning is ignored.
     */
    fun writeAndPrune(folder: BackupFolder, name: String, text: String) {
        val id = folder.create(name)
        try {
            folder.write(id, text)
        } catch (e: Exception) {
            runCatching { folder.delete(id) }
            throw e
        }
        runCatching { toDelete(folder.list(), id) }.getOrDefault(emptyList())
            .forEach { old -> runCatching { folder.delete(old.id) } }
    }

    /** "primary:Documents/Backups" -> "Documents/Backups", for display. */
    fun folderLabel(treeDocumentId: String): String =
        treeDocumentId.substringAfter(':').ifBlank { "Storage root" }
}

data class AutoBackupStatus(
    val lastSuccessAt: Long? = null,
    /** Null when the last attempt succeeded. */
    val lastError: String? = null,
    /** True once a notification was posted for the current run of failures. */
    val notified: Boolean = false,
) {
    fun succeeded(now: Long) = AutoBackupStatus(lastSuccessAt = now)
    fun failed(message: String) = copy(lastError = message)

    /** One notification per run of failures; a success or a new folder resets it. */
    val needsNotification: Boolean get() = lastError != null && !notified
}
