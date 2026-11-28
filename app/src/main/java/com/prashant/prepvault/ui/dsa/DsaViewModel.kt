package com.prashant.prepvault.ui.dsa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.data.ProblemRules
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.Spaced
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PatternGroup(val pattern: String, val problems: List<Problem>) {
    val solved: Int get() = problems.count { it.solved }
}

data class DsaUiState(
    val loading: Boolean = true,
    val all: List<Problem> = emptyList(),
    val due: List<Problem> = emptyList(),
    val byPattern: List<PatternGroup> = emptyList(),
    /** Preset patterns plus any custom ones already used, for the dropdown. */
    val patternOptions: List<String> = DsaPatterns.PRESET,
)

object DsaPatterns {
    const val UNSORTED = "No pattern"
    val PRESET = listOf(
        "Arrays & Hashing", "Two Pointers", "Sliding Window", "Stack", "Binary Search",
        "Linked List", "Trees", "Tries", "Heap / Priority Queue", "Backtracking",
        "Graphs", "Dynamic Programming", "Greedy", "Intervals", "Math & Geometry", "Bit Manipulation",
    )
}

class DsaViewModel(private val repository: Repository) : ViewModel() {

    val uiState: StateFlow<DsaUiState> = repository.observeProblems()
        .map { all ->
            val due = all.filter { Spaced.isDue(it.nextReview) }.sortedWith(ProblemRules.revisionOrder)
            val groups = all.groupBy { it.pattern.trim().ifEmpty { DsaPatterns.UNSORTED } }
                .map { (pattern, list) -> PatternGroup(pattern, list.sortedBy { it.title.lowercase() }) }
                .sortedWith(compareByDescending<PatternGroup> { it.problems.size }.thenBy { it.pattern })
            val custom = all.map { it.pattern.trim() }.filter { it.isNotEmpty() && it !in DsaPatterns.PRESET }.distinct().sorted()
            DsaUiState(
                loading = false,
                all = all,
                due = due,
                byPattern = groups,
                patternOptions = DsaPatterns.PRESET + custom,
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DsaUiState())

    fun save(problem: Problem) {
        viewModelScope.launch {
            if (problem.id == 0L) repository.addProblem(problem) else repository.updateProblem(problem)
        }
    }

    fun setConfidence(problem: Problem, confidence: Int) {
        viewModelScope.launch { repository.setProblemConfidence(problem.id, confidence) }
    }

    fun delete(problem: Problem) {
        viewModelScope.launch { repository.deleteProblem(problem) }
    }
}
