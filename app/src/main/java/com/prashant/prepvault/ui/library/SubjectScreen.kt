package com.prashant.prepvault.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.Spaced
import com.prashant.prepvault.data.Topic
import com.prashant.prepvault.data.TopicStatus
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.Tag
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.statusLabel
import com.prashant.prepvault.ui.theme.Accent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectScreen(
    subjectId: Long,
    onBack: () -> Unit,
    onAddTopic: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onQuickAdd: () -> Unit,
) {
    val viewModel = appViewModel("subject-$subjectId") { SubjectViewModel(it.container.repository, subjectId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var sortMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.subject?.name ?: "") },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    IconButton(onClick = onQuickAdd) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Quick add")
                    }
                    Box {
                        IconButton(onClick = { sortMenu = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort")
                        }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            TopicSort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(if (option == state.sort) "✓ ${option.label}" else option.label) },
                                    onClick = { viewModel.setSort(option); sortMenu = false },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTopic) { Icon(Icons.Filled.Add, contentDescription = "Add topic") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = state.statusFilter == null,
                    onClick = { viewModel.setStatusFilter(null) },
                    label = { Text("All (${state.totalCount})") },
                )
                listOf(TopicStatus.NOT_STARTED, TopicStatus.LEARNING, TopicStatus.DONE).forEach { s ->
                    FilterChip(
                        selected = state.statusFilter == s,
                        onClick = { viewModel.setStatusFilter(if (state.statusFilter == s) null else s) },
                        label = { Text(statusLabel(s)) },
                    )
                }
            }
            Text(
                "Sorted: ${state.sort.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            when {
                state.loading -> Unit
                state.topics.isEmpty() && state.totalCount == 0 ->
                    EmptyState("No topics yet.\nTap + to add your first one.")
                state.topics.isEmpty() -> EmptyState("No topics with this status.")
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.topics, key = { it.id }) { topic ->
                        TopicRow(topic, onClick = { onOpenTopic(topic.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicRow(topic: Topic, onClick: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    topic.oneLiner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(statusLabel(topic.status), Accent.forTopicStatus(topic.status))
                    Tag("confidence ${topic.confidence}/5", Accent.forConfidence(topic.confidence))
                }
            }
            if (Spaced.isDue(topic.nextReview)) {
                Tag("due", Accent.ORANGE, Modifier.padding(start = 8.dp))
            }
        }
    }
}
