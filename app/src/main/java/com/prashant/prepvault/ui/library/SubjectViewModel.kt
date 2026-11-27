package com.prashant.prepvault.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.Subject
import com.prashant.prepvault.data.Topic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TopicSort(val label: String) {
    TITLE("A-Z"),
    CONFIDENCE_LOW("Least confident"),
    CONFIDENCE_HIGH("Most confident"),
}

data class SubjectUiState(
    val loading: Boolean = true,
    val subject: Subject? = null,
    val topics: List<Topic> = emptyList(),
    val totalCount: Int = 0,
    /** null = all statuses. */
    val statusFilter: Int? = null,
    val sort: TopicSort = TopicSort.CONFIDENCE_LOW,
)

class SubjectViewModel(repository: Repository, subjectId: Long) : ViewModel() {
    private val subject = MutableStateFlow<Subject?>(null)
    private val statusFilter = MutableStateFlow<Int?>(null)
    private val sort = MutableStateFlow(TopicSort.CONFIDENCE_LOW)

    init {
        viewModelScope.launch { subject.value = repository.getSubject(subjectId) }
    }

    val uiState: StateFlow<SubjectUiState> = combine(
        repository.observeTopics(subjectId), subject, statusFilter, sort,
    ) { topics, subj, filter, sortBy ->
        val filtered = if (filter == null) topics else topics.filter { it.status == filter }
        val sorted = when (sortBy) {
            TopicSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            TopicSort.CONFIDENCE_LOW -> filtered.sortedWith(compareBy({ it.confidence }, { it.title.lowercase() }))
            TopicSort.CONFIDENCE_HIGH -> filtered.sortedWith(compareBy({ -it.confidence }, { it.title.lowercase() }))
        }
        SubjectUiState(
            loading = false,
            subject = subj,
            topics = sorted,
            totalCount = topics.size,
            statusFilter = filter,
            sort = sortBy,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubjectUiState())

    fun setStatusFilter(status: Int?) { statusFilter.value = status }
    fun setSort(value: TopicSort) { sort.value = value }
}
