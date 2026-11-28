package com.prashant.prepvault.backup

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AutoBackupSettings(
    val enabled: Boolean = false,
    /** Persisted Storage Access Framework tree URI. */
    val folderUri: String? = null,
    val status: AutoBackupStatus = AutoBackupStatus(),
)

/** Auto-backup settings in SharedPreferences. Device state, so it is not part of any backup file. */
class AutoBackupStore(context: Context) {
    private val prefs = context.getSharedPreferences("auto_backup", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AutoBackupSettings> = _settings.asStateFlow()

    val current: AutoBackupSettings get() = _settings.value

    @Synchronized
    fun update(transform: (AutoBackupSettings) -> AutoBackupSettings) {
        val next = transform(_settings.value)
        prefs.edit {
            putBoolean(KEY_ENABLED, next.enabled)
            putString(KEY_FOLDER, next.folderUri)
            putLong(KEY_LAST_SUCCESS, next.status.lastSuccessAt ?: 0L)
            putString(KEY_LAST_ERROR, next.status.lastError)
            putBoolean(KEY_NOTIFIED, next.status.notified)
        }
        _settings.value = next
    }

    private fun read() = AutoBackupSettings(
        enabled = prefs.getBoolean(KEY_ENABLED, false),
        folderUri = prefs.getString(KEY_FOLDER, null),
        status = AutoBackupStatus(
            lastSuccessAt = prefs.getLong(KEY_LAST_SUCCESS, 0L).takeIf { it > 0 },
            lastError = prefs.getString(KEY_LAST_ERROR, null),
            notified = prefs.getBoolean(KEY_NOTIFIED, false),
        ),
    )

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_FOLDER = "folder_uri"
        const val KEY_LAST_SUCCESS = "last_success_at"
        const val KEY_LAST_ERROR = "last_error"
        const val KEY_NOTIFIED = "notified"
    }
}
