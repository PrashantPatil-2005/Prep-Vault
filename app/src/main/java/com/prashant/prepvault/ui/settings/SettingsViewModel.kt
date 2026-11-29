package com.prashant.prepvault.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.backup.counts
import com.prashant.prepvault.data.ContentPack
import com.prashant.prepvault.data.LinkType
import com.prashant.prepvault.data.Reminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val busy: Boolean = false,
    /** One-shot message for a snackbar. */
    val message: String? = null,
)

/** A content import waiting for the user's yes. */
data class PendingContent(val parsed: ContentPack.Parsed, val plan: ContentPack.Plan)

/** Something a custom reminder can open. */
data class LinkOption(val type: Int, val id: Long, val label: String)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val repository = container.repository
    private val reminders = container.reminders

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    val reminderList: StateFlow<List<Reminder>> = repository.observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _linkOptions = MutableStateFlow<Map<Int, List<LinkOption>>>(emptyMap())
    /** Link picker choices by LinkType. Loaded when Settings opens. */
    val linkOptions: StateFlow<Map<Int, List<LinkOption>>> = _linkOptions.asStateFlow()

    init {
        viewModelScope.launch {
            val subjects = repository.allSubjects()
            val names = subjects.associate { it.id to it.name }
            _linkOptions.value = mapOf(
                LinkType.SUBJECT to subjects.map { LinkOption(LinkType.SUBJECT, it.id, it.name) },
                LinkType.TOPIC to repository.allTopics()
                    .sortedWith(compareBy({ names[it.subjectId].orEmpty() }, { it.title.lowercase() }))
                    .map { LinkOption(LinkType.TOPIC, it.id, "${names[it.subjectId].orEmpty()} · ${it.title}") },
                LinkType.APPLICATION to repository.allApplications()
                    .map { LinkOption(LinkType.APPLICATION, it.id, it.company) },
            )
        }
    }

    // ---- Auto backup ----

    val autoBackup = container.autoBackup.settings

    init {
        container.autoBackup.checkAccess()
    }

    fun folderLabel(uri: String): String = container.autoBackup.folderLabel(uri)

    fun setAutoBackup(enabled: Boolean) = container.autoBackup.setEnabled(enabled)

    /** [thenEnable] = the folder picker was opened by turning the switch on. */
    fun setBackupFolder(tree: Uri, thenEnable: Boolean) {
        try {
            container.autoBackup.setFolder(tree)
            if (thenEnable) container.autoBackup.setEnabled(true)
        } catch (e: SecurityException) {
            _state.update { it.copy(message = "That folder can't be used. Pick another one.") }
        }
    }

    fun backUpNow() = run("Backup") {
        container.autoBackup.run(notifyOnFailure = false) ?: "Backup saved"
    }

    // Reminder writes run on the app scope so they finish even if Settings closes.

    fun saveReminder(reminder: Reminder) {
        container.appScope.launch {
            val saved = repository.saveReminder(reminder)
            reminders.syncReminder(saved, replace = true)
        }
    }

    fun setEnabled(reminder: Reminder, enabled: Boolean) = saveReminder(reminder.copy(enabled = enabled))

    fun deleteReminder(reminder: Reminder) {
        if (reminder.isBuiltIn) return
        container.appScope.launch {
            reminders.cancelReminder(reminder.id)
            repository.deleteReminder(reminder)
        }
    }

    fun export(uri: Uri) = run("Export") {
        "Exported ${container.backup.export(uri)}"
    }

    fun import(uri: Uri) = run("Import") {
        val backup = container.backup.import(uri)
        // A backup may lack a built-in reminder (old format or hand-edited): put it back.
        repository.ensureBuiltInReminders()
        reminders.resyncAll(repository.allStates())
        reminders.syncAllReminders(repository.allReminders(), replace = true)
        "Imported ${backup.counts()}"
    }

    // ---- Study content ----

    private val _pendingContent = MutableStateFlow<PendingContent?>(null)
    val pendingContent: StateFlow<PendingContent?> = _pendingContent.asStateFlow()

    fun previewStarterContent() = preview { container.contentSource.starter() }

    fun previewContentFile(uri: Uri) = preview { container.contentSource.file(uri) }

    private fun preview(read: suspend () -> ContentPack.Parsed) {
        viewModelScope.launch {
            try {
                val parsed = read()
                val plan = repository.planContent(parsed)
                if (plan.isEmpty) {
                    _state.update { it.copy(message = nothingToAdd(plan)) }
                } else {
                    _pendingContent.value = PendingContent(parsed, plan)
                }
            } catch (e: Exception) {
                _state.update { it.copy(message = "Couldn't read the content: ${e.message ?: e.javaClass.simpleName}") }
            }
        }
    }

    fun dismissContent() {
        _pendingContent.value = null
    }

    fun addContent(pending: PendingContent) = run("Adding content") {
        val added = repository.importContent(pending.parsed)
        "Added ${added.topics.size} topics and ${added.problems.size} problems"
    }

    private fun nothingToAdd(plan: ContentPack.Plan): String = when {
        plan.duplicates > 0 -> "Nothing new: all ${plan.duplicates} items are already there"
        else -> "No topics or problems found in that file"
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
