package com.prashant.prepvault.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.ConfidenceDraft
import com.prashant.prepvault.data.Spaced
import com.prashant.prepvault.data.TopicStatus
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.ConfidenceSlider
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatDate
import com.prashant.prepvault.ui.components.openLink
import com.prashant.prepvault.ui.components.statusLabel
import com.prashant.prepvault.ui.theme.Accent
import com.prashant.prepvault.ui.theme.colors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailScreen(topicId: Long, onBack: () -> Unit, onEdit: (subjectId: Long, topicId: Long) -> Unit) {
    val viewModel = appViewModel("topic-$topicId") { TopicDetailViewModel(it.container.repository, topicId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    val topic = state.topic

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.subject?.name ?: "") },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (topic != null) {
                        IconButton(onClick = { onEdit(topic.subjectId, topic.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (state.loading) return@Scaffold
        if (topic == null) {
            EmptyState("This topic no longer exists.", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(topic.title, style = MaterialTheme.typography.headlineSmall)

            // The one-liner takes its subject's color.
            val subject = Accent.forId(topic.subjectId).colors
            Card(
                colors = CardDefaults.cardColors(containerColor = subject.container, contentColor = subject.onContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(topic.oneLiner, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
            }

            if (topic.driveLink.isNotBlank()) {
                Button(onClick = { openLink(context, topic.driveLink) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open in Drive")
                }
            }

            SectionLabel("Status")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TopicStatus.NOT_STARTED, TopicStatus.LEARNING, TopicStatus.DONE).forEach { s ->
                    FilterChip(
                        selected = topic.status == s,
                        onClick = { viewModel.setStatus(s) },
                        label = { Text(statusLabel(s)) },
                    )
                }
            }

            ConfidenceEditor(topic.confidence, onSave = viewModel::saveConfidence)

            if (topic.shortNotes.isNotBlank()) {
                SectionLabel("Short notes")
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(topic.shortNotes, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                }
            }

            val review = topic.nextReview?.let {
                if (Spaced.isDue(it)) "Due for revision now" else "Next revision ${formatDate(it)}"
            } ?: "Not scheduled"
            val last = topic.lastReviewed?.let { " · last revised ${formatDate(it)}" }.orEmpty()
            Text(
                "$review$last · stage ${topic.stage}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDelete && topic != null) {
        ConfirmDialog(
            title = "Delete topic?",
            text = "\"${topic.title}\" will be removed permanently.",
            onConfirm = { viewModel.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
}

/** Slider with its own Save / Cancel, shown only while there is an unsaved change. */
@Composable
private fun ConfidenceEditor(stored: Int, onSave: (Int) -> Unit) {
    var pending by rememberSaveable { mutableStateOf<Int?>(null) }
    val draft = ConfidenceDraft(stored, pending)
    // Once the saved value arrives, forget the draft so later changes aren't mistaken for edits.
    LaunchedEffect(stored) { if (pending == stored) pending = null }

    Column {
        ConfidenceSlider(draft.shown) { pending = draft.moved(it).pending }
        if (draft.hasChange) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { pending = draft.cancelled().pending }) { Text("Cancel") }
                Button(onClick = { draft.save(onSave) }) { Text("Save") }
            }
        }
    }
}
