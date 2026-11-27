package com.prashant.prepvault.ui.interviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.Interview
import com.prashant.prepvault.data.InterviewStatus
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.Spaced
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class InterviewsUiState(
    val loading: Boolean = true,
    val upcoming: List<Interview> = emptyList(),
    val past: List<Interview> = emptyList(),
)

class InterviewsViewModel(repository: Repository) : ViewModel() {
    /**
     * Upcoming: still marked upcoming and scheduled today or later (soonest first).
     * Past: everything else (most recent first).
     */
    val uiState: StateFlow<InterviewsUiState> = repository.observeInterviews()
        .map { all ->
            val today = Spaced.today()
            val (upcoming, past) = all.partition { it.status == InterviewStatus.UPCOMING && it.dateTime >= today }
            InterviewsUiState(
                loading = false,
                upcoming = upcoming.sortedBy { it.dateTime },
                past = past.sortedByDescending { it.dateTime },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InterviewsUiState())
}
