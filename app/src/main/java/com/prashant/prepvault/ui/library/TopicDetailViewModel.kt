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

data class TopicDetailUiState(
    val loading: Boolean = true,
    val topic: Topic? = null,
    val subject: Subject? = null,
)

class TopicDetailViewModel(private val repository: Repository, topicId: Long) : ViewModel() {
    private val subject = MutableStateFlow<Subject?>(null)

    val uiState: StateFlow<TopicDetailUiState> =
        combine(repository.observeTopic(topicId), subject) { topic, subj ->
            if (topic != null && subj?.id != topic.subjectId) {
                viewModelScope.launch { subject.value = repository.getSubject(topic.subjectId) }
            }
            TopicDetailUiState(loading = false, topic = topic, subject = subj)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TopicDetailUiState())

    /** Called only by the Save button under the slider. */
    fun saveConfidence(value: Int) {
        val t = uiState.value.topic ?: return
        if (t.confidence == value) return
        viewModelScope.launch { repository.updateTopic(t.copy(confidence = value)) }
    }

    fun setStatus(value: Int) {
        val t = uiState.value.topic ?: return
        viewModelScope.launch { repository.updateTopic(t.copy(status = value)) }
    }

    fun delete(onDeleted: () -> Unit) {
        val t = uiState.value.topic ?: return
        viewModelScope.launch {
            repository.deleteTopic(t)
            onDeleted()
        }
    }
}
