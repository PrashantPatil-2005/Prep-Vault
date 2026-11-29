package com.prashant.prepvault.ui.revise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.ApplicationWithRounds
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.SubjectWithCounts
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Where a revise session pulls its cards from. Stored as a string in the nav route. */
object ReviseSource {
    const val DUE = "due"
    const val SUBJECT = "subject"
    const val APPLICATION = "application"
    const val WEAK = "weak"
}

data class RevisePickerUiState(
    val loading: Boolean = true,
    val dueTopics: Int = 0,
    val dueProblems: Int = 0,
    /** Active (in-progress) applications. */
    val applications: List<ApplicationWithRounds> = emptyList(),
    val subjects: List<SubjectWithCounts> = emptyList(),
)

class ReviseViewModel(repository: Repository) : ViewModel() {
    val uiState: StateFlow<RevisePickerUiState> = combine(
        repository.observeDueTopics(),
        repository.observeDueProblems(),
        repository.observeApplicationsWithRounds(),
        repository.observeSubjectsWithCounts(),
    ) { topics, problems, apps, subjects ->
        RevisePickerUiState(
            loading = false,
            dueTopics = topics.size,
            dueProblems = problems.size,
            applications = apps.filter { it.application.status == ApplicationStatus.IN_PROGRESS },
            subjects = subjects,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RevisePickerUiState())
}
