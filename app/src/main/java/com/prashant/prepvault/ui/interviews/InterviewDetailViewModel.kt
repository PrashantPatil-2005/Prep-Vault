package com.prashant.prepvault.ui.interviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.data.Interview
import com.prashant.prepvault.data.Subject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InterviewDetailUiState(
    val loading: Boolean = true,
    val interview: Interview? = null,
    val focus: List<Subject> = emptyList(),
)

class InterviewDetailViewModel(private val container: AppContainer, interviewId: Long) : ViewModel() {
    private val repository = container.repository

    val uiState: StateFlow<InterviewDetailUiState> = combine(
        repository.observeInterview(interviewId),
        repository.observeFocusSubjects(interviewId),
    ) { interview, focus ->
        InterviewDetailUiState(loading = false, interview = interview, focus = focus)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InterviewDetailUiState())

    fun setStatus(status: Int) {
        val i = uiState.value.interview ?: return
        viewModelScope.launch {
            val updated = i.copy(status = status)
            repository.saveInterview(updated, uiState.value.focus.map { it.id })
            // Not upcoming any more -> alerts are cancelled; back to upcoming -> rescheduled.
            container.reminders.scheduleInterview(updated)
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val i = uiState.value.interview ?: return
        viewModelScope.launch {
            container.reminders.cancelInterview(i.id)
            repository.deleteInterview(i)
            onDeleted()
        }
    }
}
