package com.prashant.prepvault.ui.interviews

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.ApplicationWithRounds
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.RoundFlow
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.LetterAvatar
import com.prashant.prepvault.ui.components.Tag
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.applicationStatusLabel
import com.prashant.prepvault.ui.components.roundStateText
import com.prashant.prepvault.ui.theme.Accent
import com.prashant.prepvault.ui.theme.colors

/** Interviews tab: one card per application, Active / Closed. */
@Composable
fun ApplicationsScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val viewModel = appViewModel { ApplicationsViewModel(it.container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val now = rememberNow()

    RoundResultEffects(viewModel.results, snackbar)

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Add application") }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                "Interviews",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
            )
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Active (${state.active.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Closed (${state.closed.size})") })
            }
            val list = if (tab == 0) state.active else state.closed
            when {
                state.loading -> Unit
                list.isEmpty() -> EmptyState(
                    if (tab == 0) "No active applications.\nTap + to add one." else "No closed applications yet."
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(list, key = { it.application.id }) { item ->
                        ApplicationCard(
                            item = item,
                            now = now,
                            onClick = { onOpen(item.application.id) },
                            onResult = { round, cleared -> viewModel.results.record(round.id, cleared) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplicationCard(
    item: ApplicationWithRounds,
    now: Long,
    onClick: () -> Unit,
    onResult: (Round, Boolean) -> Unit,
) {
    val app = item.application
    val current = RoundFlow.currentRound(item.rounds)
    // Result pending (scheduled, time passed): record it right here.
    val pending = current?.takeIf { app.status == ApplicationStatus.IN_PROGRESS && it.isResultPending(now) }

    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LetterAvatar(app.company, Accent.forId(app.id))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.company, style = MaterialTheme.typography.titleMedium)
                    if (app.role.isNotBlank()) {
                        Text(app.role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Tag(applicationStatusLabel(app.status), Accent.forApplicationStatus(app.status))
            }
            if (item.rounds.isNotEmpty()) {
                Text(
                    progressText(item.rounds, current, now),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (pending != null) {
                Text(
                    "${pending.name}: result pending",
                    style = MaterialTheme.typography.labelLarge,
                    color = Accent.AMBER.colors.color,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onResult(pending, false) }, modifier = Modifier.weight(1f)) { Text("Not cleared") }
                    Button(onClick = { onResult(pending, true) }, modifier = Modifier.weight(1f)) { Text("Cleared") }
                }
            }
        }
    }
}

/** Progress line with the current round in bold. */
private fun progressText(rounds: List<Round>, current: Round?, now: Long) = buildAnnotatedString {
    rounds.forEachIndexed { i, r ->
        if (i > 0) append(" > ")
        val text = roundStateText(r, now)?.let { "${r.name}: $it" } ?: r.name
        if (r.id == current?.id) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text) } else append(text)
    }
}
