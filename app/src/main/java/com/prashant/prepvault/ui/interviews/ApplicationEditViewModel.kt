package com.prashant.prepvault.ui.interviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.data.Application
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ApplicationForm(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val company: String = "",
    val role: String = "",
    val status: Int = ApplicationStatus.IN_PROGRESS,
    val jdLink: String = "",
    val notes: String = "",
    val focus: Set<Long> = emptySet(),
    val subjects: List<Subject> = emptyList(),
    /** Set after saving: the application id to open. */
    val savedId: Long? = null,
) {
    val canSave: Boolean get() = company.isNotBlank()
}

class ApplicationEditViewModel(private val container: AppContainer, private val applicationId: Long) : ViewModel() {
    private val repository = container.repository
    private val _form = MutableStateFlow(ApplicationForm())
    val form: StateFlow<ApplicationForm> = _form.asStateFlow()
    private var original: Application? = null

    init {
        viewModelScope.launch {
            val subjects = repository.allSubjects()
            val existing = if (applicationId != 0L) repository.getApplication(applicationId) else null
            original = existing
            _form.value = if (existing != null) {
                ApplicationForm(
                    loading = false,
                    isNew = false,
                    company = existing.company,
                    role = existing.role,
                    status = existing.status,
                    jdLink = existing.jdLink,
                    notes = existing.notes,
                    focus = repository.focusSubjectIds(existing.id).toSet(),
                    subjects = subjects,
                )
            } else {
                ApplicationForm(loading = false, subjects = subjects)
            }
        }
    }

    fun update(transform: (ApplicationForm) -> ApplicationForm) = _form.update(transform)

    fun toggleFocus(subjectId: Long) = _form.update {
        it.copy(focus = if (subjectId in it.focus) it.focus - subjectId else it.focus + subjectId)
    }

    fun save() {
        val f = _form.value
        if (!f.canSave) return
        viewModelScope.launch {
            val existing = original
            val id = if (existing == null) {
                repository.createApplication(
                    Application(company = f.company.trim(), role = f.role.trim(), jdLink = f.jdLink.trim(), notes = f.notes.trimEnd()),
                    f.focus.toList(),
                )
            } else {
                val updated = existing.copy(
                    company = f.company.trim(),
                    role = f.role.trim(),
                    status = f.status,
                    jdLink = f.jdLink.trim(),
                    notes = f.notes.trimEnd(),
                )
                repository.updateApplication(updated, f.focus.toList())
                existing.id
            }
            // A status change by hand can turn alerts on or off.
            repository.state(id)?.let(container.reminders::syncApplication)
            _form.update { it.copy(savedId = id) }
        }
    }
}
