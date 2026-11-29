package com.prashant.prepvault.ui.revise

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.RoundFlow
import com.prashant.prepvault.data.RoundStatus
import com.prashant.prepvault.ui.components.HeroCard
import com.prashant.prepvault.ui.components.LetterAvatar
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatCountdown
import com.prashant.prepvault.ui.theme.Accent

/** Revise tab: pick a source (everything due, an interview, a subject) and Rapid or Deep. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReviseScreen(onStart: (source: String, id: Long, deep: Boolean) -> Unit, onDebug: () -> Unit) {
    val viewModel = appViewModel { ReviseViewModel(it.container.repository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deep by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            // Long-press the header: hidden notification debug screen.
            Text(
                "Revise",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .combinedClickable(onClick = {}, onLongClick = onDebug),
            )
        }
        item {
            ModeToggle(deep = deep, onChange = { deep = it }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
        }
        item {
            val total = state.dueTopics + state.dueProblems
            HeroCard(onClick = { onStart(ReviseSource.DUE, 0, deep) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Everything due", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (total == 0) "Nothing due today" else "${state.dueTopics} topics · ${state.dueProblems} problems",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
        if (state.applications.isNotEmpty()) {
            item { SectionLabel("For an application", Modifier.padding(top = 12.dp)) }
            items(state.applications, key = { "a-${it.application.id}" }) { item ->
                val current = RoundFlow.currentRound(item.rounds)
                val subtitle = when {
                    current == null -> "No open rounds"
                    current.isResultPending() -> "${current.name} · result pending"
                    current.dateTime != null && current.status == RoundStatus.SCHEDULED ->
                        "${current.name} · ${formatCountdown(current.dateTime)}"
                    else -> "${current.name} · not scheduled"
                }
                SourceRow(
                    title = item.application.company,
                    accent = Accent.forId(item.application.id),
                    subtitle = subtitle,
                    onClick = { onStart(ReviseSource.APPLICATION, item.application.id, deep) },
                )
            }
        }
        item { SectionLabel("By subject", Modifier.padding(top = 12.dp)) }
        items(state.subjects, key = { "s-${it.id}" }) { subject ->
            val due = if (subject.dueCount > 0) " · ${subject.dueCount} due" else ""
            SourceRow(
                title = subject.name,
                accent = Accent.forId(subject.id),
                subtitle = "${subject.topicCount} topics$due",
                onClick = { onStart(ReviseSource.SUBJECT, subject.id, deep) },
            )
        }
    }
}

@Composable
fun ModeToggle(deep: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier) {
        SegmentedButton(
            selected = !deep,
            onClick = { onChange(false) },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            label = { Text("Rapid") },
        )
        SegmentedButton(
            selected = deep,
            onClick = { onChange(true) },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            label = { Text("Deep") },
        )
    }
}

@Composable
private fun SourceRow(title: String, subtitle: String, accent: Accent, onClick: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LetterAvatar(title, accent)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
