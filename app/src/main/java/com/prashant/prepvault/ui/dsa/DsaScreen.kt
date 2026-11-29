package com.prashant.prepvault.ui.dsa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.data.Spaced
import com.prashant.prepvault.ui.components.AccentProgress
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.Tag
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.openLink
import com.prashant.prepvault.ui.theme.Accent
import com.prashant.prepvault.ui.theme.colors

object DsaTab {
    const val ALL = 0
    const val DUE = 1
    const val BY_PATTERN = 2
}

/** DSA tab. Tapping a problem opens the same sheet used to add, in edit mode. */
@Composable
fun DsaScreen(initialTab: Int = DsaTab.ALL) {
    val viewModel = appViewModel { DsaViewModel(it.container.repository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var sheetOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Problem?>(null) }
    val context = LocalContext.current

    val open: (Problem?) -> Unit = { editing = it; sheetOpen = true }
    val onLink: (Problem) -> Unit = { openLink(context, it.link) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { open(null) }) { Icon(Icons.Filled.Add, contentDescription = "Add problem") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                "DSA",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp),
            )
            Text(
                "${state.all.count { it.solved }} solved · ${state.all.size} total",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == DsaTab.ALL, onClick = { tab = DsaTab.ALL }, text = { Text("All") })
                Tab(selected = tab == DsaTab.DUE, onClick = { tab = DsaTab.DUE }, text = { Text("Due (${state.due.size})") })
                Tab(selected = tab == DsaTab.BY_PATTERN, onClick = { tab = DsaTab.BY_PATTERN }, text = { Text("By pattern") })
            }
            if (state.loading) return@Column
            when (tab) {
                DsaTab.ALL -> ProblemList(state.all, "No problems yet.\nTap + to log one you solved.", open, onLink)
                DsaTab.DUE -> ProblemList(state.due, "Nothing due today.", open, onLink)
                else -> PatternList(state.byPattern, open, onLink)
            }
        }
    }

    if (sheetOpen) {
        ProblemSheet(
            problem = editing,
            patternOptions = state.patternOptions,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
            onDismiss = { sheetOpen = false },
        )
    }
}

@Composable
private fun ProblemList(
    problems: List<Problem>,
    emptyText: String,
    onOpen: (Problem) -> Unit,
    onLink: (Problem) -> Unit,
) {
    if (problems.isEmpty()) {
        EmptyState(emptyText)
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(problems, key = { it.id }) { ProblemRow(it, onOpen, onLink) }
    }
}

@Composable
private fun PatternList(groups: List<PatternGroup>, onOpen: (Problem) -> Unit, onLink: (Problem) -> Unit) {
    if (groups.isEmpty()) {
        EmptyState("No problems yet.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { group ->
            item(key = "header-${group.pattern}") {
                Column(Modifier.padding(top = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(group.pattern, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            "${group.solved}/${group.problems.size} solved",
                            style = MaterialTheme.typography.labelLarge,
                            color = Accent.GREEN.colors.color,
                        )
                    }
                    AccentProgress(
                        progress = group.solved.toFloat() / group.problems.size,
                        accent = Accent.GREEN,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            items(group.problems, key = { "p-${it.id}" }) { ProblemRow(it, onOpen, onLink) }
        }
    }
}

@Composable
private fun ProblemRow(problem: Problem, onOpen: (Problem) -> Unit, onLink: (Problem) -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable { onOpen(problem) }) {
        Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (problem.solved) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "Solved",
                            tint = Accent.GREEN.colors.color,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                    Text(problem.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(difficultyLabel(problem.difficulty), Accent.forDifficulty(problem.difficulty))
                    Tag("confidence ${problem.confidence}/5", Accent.forConfidence(problem.confidence))
                }
                val meta = listOf(problem.pattern, problem.platform).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (problem.insight.isNotBlank()) {
                    Text(
                        problem.insight,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            if (Spaced.isDue(problem.nextReview)) Tag("due", Accent.ORANGE)
            if (problem.link.isNotBlank()) {
                IconButton(onClick = { onLink(problem) }) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open link")
                }
            }
        }
    }
}
