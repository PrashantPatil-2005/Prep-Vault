package com.prashant.prepvault.ui.interviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.ApplicationWithRounds
import com.prashant.prepvault.data.RoundStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ApplicationsUiState(
    val loading: Boolean = true,
    val active: List<ApplicationWithRounds> = emptyList(),
    val closed: List<ApplicationWithRounds> = emptyList(),
)

class ApplicationsViewModel(container: AppContainer) : ViewModel() {
    val results = RoundResultHandler(container)

    /**
     * Active = IN_PROGRESS, sorted by the next scheduled round (unscheduled last, newest first).
     * Closed = OFFER / REJECTED / WITHDRAWN, newest first.
     */
    val uiState: StateFlow<ApplicationsUiState> = container.repository.observeApplicationsWithRounds()
        .map { all ->
            val (active, closed) = all.partition { it.application.status == ApplicationStatus.IN_PROGRESS }
            ApplicationsUiState(
                loading = false,
                active = active.sortedWith(
                    compareBy<ApplicationWithRounds> { nextScheduled(it) ?: Long.MAX_VALUE }
                        .thenByDescending { it.application.createdAt },
                ),
                closed = closed.sortedByDescending { it.application.createdAt },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApplicationsUiState())

    private fun nextScheduled(a: ApplicationWithRounds): Long? =
        a.rounds.filter { it.status == RoundStatus.SCHEDULED }.mapNotNull { it.dateTime }.minOrNull()
}
