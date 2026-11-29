package com.prashant.prepvault.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.RoundWithCompany
import com.prashant.prepvault.data.StreakRules
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.SubjectWithCounts
import com.prashant.prepvault.data.Topic
import com.prashant.prepvault.data.WeakSpots
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class OneLiner(val topic: Topic, val subjectName: String)

data class HomeUiState(
    val loading: Boolean = true,
    /** Scheduled rounds of in-progress applications, soonest first. The screen splits on now. */
    val scheduledRounds: List<RoundWithCompany> = emptyList(),
    val dueTopics: Int = 0,
    val dueProblems: Int = 0,
    val oneLiner: OneLiner? = null,
    val subjects: List<SubjectWithCounts> = emptyList(),
    val weak: List<WeakSpots.Item> = emptyList(),
    val streakDays: Int = 0,
    val reviewsThisWeek: Int = 0,
)

class HomeViewModel(private val repository: Repository) : ViewModel() {
    private val oneLiner = MutableStateFlow<OneLiner?>(null)

    init {
        refreshOneLiner()
    }

    private val weak = combine(repository.observeAllTopics(), repository.observeProblems(), WeakSpots::list)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeScheduledRounds(),
        repository.observeDueTopics(),
        repository.observeDueProblems(),
        repository.observeSubjectsWithCounts(),
        oneLiner,
    ) { rounds, topics, problems, subjects, line ->
        HomeUiState(
            loading = false,
            scheduledRounds = rounds,
            dueTopics = topics.size,
            dueProblems = problems.size,
            oneLiner = line,
            subjects = subjects,
        )
    }.combine(weak) { state, items -> state.copy(weak = items) }
        .combine(repository.observeStudyDays()) { state, days ->
            val today = LocalDate.now().toEpochDay()
            state.copy(
                streakDays = StreakRules.current(days, today),
                reviewsThisWeek = StreakRules.lastWeek(days, today),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /**
     * Today's one-liner: picked from due or low-confidence topics (any topic as fallback),
     * seeded by the date so it stays the same all day.
     */
    fun refreshOneLiner() {
        viewModelScope.launch {
            val candidates = repository.oneLinerCandidates().ifEmpty { repository.allTopics() }
            val topic = candidates.sortedBy { it.id }
                .randomOrNull(kotlin.random.Random(LocalDate.now().toEpochDay()))
            oneLiner.value = topic?.let { OneLiner(it, repository.getSubject(it.subjectId)?.name.orEmpty()) }
        }
    }
}
