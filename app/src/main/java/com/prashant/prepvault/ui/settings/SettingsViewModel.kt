package com.prashant.prepvault.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.backup.counts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val dailyHour: Int,
    val dailyMinute: Int,
    val dsaHour: Int,
    val dsaMinute: Int,
    val busy: Boolean = false,
    /** One-shot message for a snackbar. */
    val message: String? = null,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val prefs = container.notifyPrefs
    private val _state = MutableStateFlow(
        SettingsUiState(prefs.dailyHour, prefs.dailyMinute, prefs.dsaHour, prefs.dsaMinute)
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    fun setDailyTime(hour: Int, minute: Int) {
        prefs.dailyHour = hour
        prefs.dailyMinute = minute
        container.reminders.rescheduleDaily()
        _state.update { it.copy(dailyHour = hour, dailyMinute = minute) }
    }

    fun setDsaTime(hour: Int, minute: Int) {
        prefs.dsaHour = hour
        prefs.dsaMinute = minute
        container.reminders.rescheduleDaily()
        _state.update { it.copy(dsaHour = hour, dsaMinute = minute) }
    }

    fun export(uri: Uri) = run("Export") {
        "Exported ${container.backup.export(uri)}"
    }

    fun import(uri: Uri) = run("Import") {
        val backup = container.backup.import(uri)
        container.reminders.resyncAll(container.repository.allStates())
        "Imported ${backup.counts()}"
    }

    fun messageShown() = _state.update { it.copy(message = null) }

    private fun run(label: String, block: suspend () -> String) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val msg = try {
                block()
            } catch (e: Exception) {
                "$label failed: ${e.message ?: e.javaClass.simpleName}"
            }
            _state.update { it.copy(busy = false, message = msg) }
        }
    }
}
