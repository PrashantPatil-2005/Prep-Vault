package com.prashant.prepvault.ui.interviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.data.Interview
import com.prashant.prepvault.data.InterviewRound
import com.prashant.prepvault.data.InterviewStatus
import com.prashant.prepvault.data.Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class InterviewForm(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val company: String = "",
    val role: String = "",
    val date: LocalDate = LocalDate.now().plusDays(1),
    val time: LocalTime = LocalTime.of(10, 0),
    val round: String = InterviewRound.TECHNICAL,
    val status: Int = InterviewStatus.UPCOMING,
    val jdLink: String = "",
    val notes: String = "",
    val focus: Set<Long> = emptySet(),
    val subjects: List<Subject> = emptyList(),
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = company.isNotBlank()
    val dateTimeMillis: Long
        get() = date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

class InterviewEditViewModel(
    private val container: AppContainer,
    private val interviewId: Long,
) : ViewModel() {
    private val repository = container.repository
    private val _form = MutableStateFlow(InterviewForm())
    val form: StateFlow<InterviewForm> = _form.asStateFlow()
    private var original: Interview? = null

    init {
        viewModelScope.launch {
            val subjects = repository.allSubjects()
            val existing = if (interviewId != 0L) repository.getInterview(interviewId) else null
            original = existing
            _form.value = if (existing != null) {
                val zdt = java.time.Instant.ofEpochMilli(existing.dateTime).atZone(ZoneId.systemDefault())
                InterviewForm(
                    loading = false,
                    isNew = false,
                    company = existing.company,
                    role = existing.role,
                    date = zdt.toLocalDate(),
                    time = zdt.toLocalTime().withSecond(0).withNano(0),
                    round = existing.round,
                    status = existing.status,
                    jdLink = existing.jdLink,
                    notes = existing.notes,
                    focus = repository.focusSubjectIds(existing.id).toSet(),
                    subjects = subjects,
                )
            } else {
                InterviewForm(loading = false, subjects = subjects)
            }
        }
    }

    fun update(transform: (InterviewForm) -> InterviewForm) = _form.update(transform)

    fun toggleFocus(subjectId: Long) = _form.update {
        it.copy(focus = if (subjectId in it.focus) it.focus - subjectId else it.focus + subjectId)
    }

    fun save() {
        val f = _form.value
        if (!f.canSave) return
        viewModelScope.launch {
            val base = original ?: Interview(company = "", dateTime = 0)
            val interview = base.copy(
                company = f.company.trim(),
                role = f.role.trim(),
                dateTime = f.dateTimeMillis,
                round = f.round,
                status = f.status,
                jdLink = f.jdLink.trim(),
                notes = f.notes.trimEnd(),
            )
            val id = repository.saveInterview(interview, f.focus.toList())
            // Unique work per interview id: an edit replaces the old alerts.
            container.reminders.scheduleInterview(interview.copy(id = id))
            _form.update { it.copy(saved = true) }
        }
    }
}
