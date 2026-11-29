package com.prashant.prepvault.ui.interviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.data.Application
import com.prashant.prepvault.data.Readiness
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.Subject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ApplicationDetailUiState(
    val loading: Boolean = true,
    val application: Application? = null,
    val rounds: List<Round> = emptyList(),
    val focus: List<Subject> = emptyList(),
    val readiness: Readiness? = null,
)

class ApplicationDetailViewModel(private val container: AppContainer, private val applicationId: Long) : ViewModel() {
    private val repository = container.repository
    private val reminders = container.reminders
    val results = RoundResultHandler(container)

    val uiState: StateFlow<ApplicationDetailUiState> = combine(
        repository.observeApplication(applicationId),
        repository.observeRounds(applicationId),
        repository.observeFocusSubjects(applicationId),
    ) { app, rounds, focus ->
        ApplicationDetailUiState(loading = false, application = app, rounds = rounds, focus = focus)
    }.combine(
        combine(repository.observeAllTopics(), repository.observeProblems()) { t, p -> t to p },
    ) { state, (topics, problems) ->
        state.copy(readiness = if (state.focus.isEmpty()) null else Readiness.of(state.focus, topics, problems))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApplicationDetailUiState())

    /** Overall status set by hand; rounds untouched, alerts follow. */
    fun setStatus(status: Int) = write { repository.setApplicationStatus(applicationId, status) }

    /** New round when [round].id == 0, otherwise an edit (status changes go through RoundFlow). */
    fun saveRound(round: Round) = write {
        if (round.id == 0L) repository.addRound(applicationId, round.name, round.dateTime, round.notes)
        else repository.updateRound(round)
    }

    fun deleteRound(round: Round) = write {
        reminders.cancelRound(round.id)
        repository.deleteRound(round.id)
    }

    fun moveRound(round: Round, delta: Int) = write { repository.moveRound(round.id, delta) }

    fun delete(onDeleted: () -> Unit) {
        val app = uiState.value.application ?: return
        container.appScope.launch {
            reminders.cancelApplication(app.id)
            repository.deleteApplication(app)
        }
        onDeleted()
    }

    /** Runs a change on the app scope (survives leaving the screen), then re-syncs alerts. */
    private fun write(block: suspend () -> Unit) {
        container.appScope.launch {
            block()
            repository.state(applicationId)?.let(reminders::syncApplication)
        }
    }
}
