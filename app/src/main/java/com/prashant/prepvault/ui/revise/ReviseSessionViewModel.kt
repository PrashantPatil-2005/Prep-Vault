package com.prashant.prepvault.ui.revise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.Topic
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ReviseCard {
    val key: String

    data class TopicCard(val topic: Topic, val subjectName: String) : ReviseCard {
        override val key get() = "t-${topic.id}"
    }

    data class ProblemCard(val problem: Problem) : ReviseCard {
        override val key get() = "p-${problem.id}"
    }
}

data class ReviseSessionUiState(
    val loading: Boolean = true,
    val title: String = "",
    val cards: List<ReviseCard> = emptyList(),
    /** Card index -> true for Got it, false for Shaky. Each card can be answered once. */
    val answers: Map<Int, Boolean> = emptyMap(),
    val deep: Boolean = false,
) {
    val gotIt: Int get() = answers.values.count { it }
    val shaky: Int get() = answers.values.count { !it }
}

/**
 * The queue is a snapshot taken when the session opens, so answering a card (which moves its
 * nextReview) never reshuffles the pager.
 */
class ReviseSessionViewModel(
    private val repository: Repository,
    source: String,
    id: Long,
    deep: Boolean,
) : ViewModel() {
    private val _state = MutableStateFlow(ReviseSessionUiState(deep = deep))
    val state: StateFlow<ReviseSessionUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val (title, queue) = when (source) {
                ReviseSource.APPLICATION -> {
                    val app = repository.getApplication(id)
                    "Revise · ${app?.company ?: "application"}" to repository.revisionQueueForApplication(id)
                }
                ReviseSource.SUBJECT -> {
                    val subject = repository.getSubject(id)
                    "Revise · ${subject?.name ?: "subject"}" to repository.revisionQueueForSubject(id)
                }
                ReviseSource.WEAK -> "Weak spots" to repository.revisionQueueWeak()
                else -> "Everything due" to repository.revisionQueueDue()
            }
            val names = repository.allSubjects().associate { it.id to it.name }
            val cards = queue.first.map { ReviseCard.TopicCard(it, names[it.subjectId].orEmpty()) } +
                queue.second.map { ReviseCard.ProblemCard(it) }
            _state.update { it.copy(loading = false, title = title, cards = cards) }
        }
    }

    fun setDeep(deep: Boolean) = _state.update { it.copy(deep = deep) }

    fun answer(index: Int, gotIt: Boolean) {
        val s = _state.value
        if (index in s.answers) return
        val card = s.cards.getOrNull(index) ?: return
        _state.update { it.copy(answers = it.answers + (index to gotIt)) }
        viewModelScope.launch {
            // NonCancellable: closing the session right after tapping clears the ViewModel,
            // which would otherwise cancel this write before it reaches the database.
            withContext(NonCancellable) {
                // Re-read so a change made elsewhere since the snapshot isn't overwritten.
                when (card) {
                    is ReviseCard.TopicCard -> repository.getTopic(card.topic.id)?.let { current ->
                        repository.reviewTopic(current, gotIt)
                        // Show the new confidence on the card instead of the stale snapshot value.
                        repository.getTopic(current.id)?.let { updated ->
                            _state.update { s ->
                                s.copy(cards = s.cards.toMutableList().also { list ->
                                    list[index] = card.copy(topic = updated)
                                })
                            }
                        }
                    }
                    is ReviseCard.ProblemCard -> repository.getProblem(card.problem.id)?.let { current ->
                        repository.reviewProblem(current, gotIt)
                        repository.getProblem(current.id)?.let { updated ->
                            _state.update { s ->
                                s.copy(cards = s.cards.toMutableList().also { list ->
                                    list[index] = card.copy(problem = updated)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}
