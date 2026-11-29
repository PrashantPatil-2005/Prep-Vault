package com.prashant.prepvault.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.SubjectRules
import com.prashant.prepvault.data.SubjectWithCounts
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val loading: Boolean = true,
    val subjects: List<SubjectWithCounts> = emptyList(),
)

class LibraryViewModel(private val repository: Repository) : ViewModel() {

    fun addSubject(name: String) {
        viewModelScope.launch {
            val existing = repository.allSubjects().map { it.name }
            if (SubjectRules.nameError(name, existing) == null) {
                repository.addSubject(SubjectRules.clean(name))
            }
        }
    }

    val uiState: StateFlow<LibraryUiState> = repository.observeSubjectsWithCounts()
        .map { LibraryUiState(loading = false, subjects = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PrepVaultApp
                LibraryViewModel(app.container.repository)
            }
        }
    }
}
