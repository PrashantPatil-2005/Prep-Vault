package com.prashant.prepvault.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.prashant.prepvault.data.Repository
import com.prashant.prepvault.data.Topic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TopicForm(
    val loading: Boolean = true,
    val isNew: Boolean = true,
    val subjectName: String = "",
    val title: String = "",
    val oneLiner: String = "",
    val shortNotes: String = "",
    val driveLink: String = "",
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = title.isNotBlank() && oneLiner.isNotBlank()
}

class TopicEditViewModel(
    private val repository: Repository,
    private val subjectId: Long,
    private val topicId: Long,
) : ViewModel() {
    private val _form = MutableStateFlow(TopicForm())
    val form: StateFlow<TopicForm> = _form.asStateFlow()
    private var original: Topic? = null

    init {
        viewModelScope.launch {
            val existing = if (topicId != 0L) repository.getTopic(topicId) else null
            original = existing
            val subject = repository.getSubject(existing?.subjectId ?: subjectId)
            _form.value = if (existing != null) {
                TopicForm(
                    loading = false,
                    isNew = false,
                    subjectName = subject?.name.orEmpty(),
                    title = existing.title,
                    oneLiner = existing.oneLiner,
                    shortNotes = existing.shortNotes,
                    driveLink = existing.driveLink,
                )
            } else {
                TopicForm(
                    loading = false,
                    isNew = true,
                    subjectName = subject?.name.orEmpty(),
                    // Projects / Research: pre-fill the template so it can be edited in place.
                    shortNotes = if (subject?.isTemplated == true) Repository.TEMPLATE_NOTES else "",
                )
            }
        }
    }

    fun update(transform: (TopicForm) -> TopicForm) = _form.update(transform)

    fun save() {
        val f = _form.value
        if (!f.canSave) return
        viewModelScope.launch {
            val existing = original
            if (existing == null) {
                repository.addTopic(
                    Topic(
                        subjectId = subjectId,
                        title = f.title.trim(),
                        oneLiner = f.oneLiner.trim(),
                        shortNotes = f.shortNotes.trimEnd(),
                        driveLink = f.driveLink.trim(),
                    )
                )
            } else {
                repository.updateTopic(
                    existing.copy(
                        title = f.title.trim(),
                        oneLiner = f.oneLiner.trim(),
                        shortNotes = f.shortNotes.trimEnd(),
                        driveLink = f.driveLink.trim(),
                    )
                )
            }
            _form.update { it.copy(saved = true) }
        }
    }
}
