package com.prashant.prepvault.ui.interviews

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.Readiness
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.RoundFlow
import com.prashant.prepvault.data.RoundStatus
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.applicationStatusLabel
import com.prashant.prepvault.ui.components.formatCountdown
import com.prashant.prepvault.ui.components.formatDateTime
import com.prashant.prepvault.ui.components.openLink
import com.prashant.prepvault.ui.components.roundStateText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApplicationDetailScreen(
    applicationId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onRevise: (Long) -> Unit,
) {
    val viewModel = appViewModel("application-$applicationId") { ApplicationDetailViewModel(it.container, applicationId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Round?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val now = rememberNow()
    val app = state.application

    RoundResultEffects(viewModel.results, snackbar)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Application") },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (app != null) {
                        IconButton(onClick = { onEdit(app.id) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading) return@Scaffold
        if (app == null) {
            EmptyState("This application no longer exists.", Modifier.padding(padding))
            return@Scaffold
        }
        val current = RoundFlow.currentRound(state.rounds)
        val nextScheduled = state.rounds
            .filter { it.status == RoundStatus.SCHEDULED && it.dateTime != null && it.dateTime >= now }
            .minByOrNull { it.dateTime!! }

        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(app.company, style = MaterialTheme.typography.headlineSmall)
                if (app.role.isNotBlank()) {
                    Text(app.role, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (nextScheduled != null && app.status == ApplicationStatus.IN_PROGRESS) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(nextScheduled.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            formatCountdown(nextScheduled.dateTime!!, now),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(formatDateTime(nextScheduled.dateTime), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            Button(onClick = { onRevise(app.id) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Bolt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Revise for this")
            }
            if (app.jdLink.isNotBlank()) {
                OutlinedButton(onClick = { openLink(context, app.jdLink) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open JD")
                }
            }

            state.readiness?.let { ReadinessCard(it) }

            SectionLabel("Rounds")
            state.rounds.forEach { round ->
                RoundRow(
                    round = round,
                    isCurrent = round.id == current?.id && app.status == ApplicationStatus.IN_PROGRESS,
                    now = now,
                    onClick = { editing = round },
                    onResult = { cleared -> viewModel.results.record(round.id, cleared) },
                )
            }
            TextButton(onClick = { editing = Round(applicationId = app.id, position = state.rounds.size, name = "") }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add round")
            }

            SectionLabel("Overall status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ApplicationStatus.all.forEach { s ->
                    FilterChip(
                        selected = app.status == s,
                        onClick = { viewModel.setStatus(s) },
                        label = { Text(applicationStatusLabel(s)) },
                    )
                }
            }

            SectionLabel("Focus subjects")
            if (state.focus.isEmpty()) {
                Text(
                    "None picked. Edit the application to choose what to revise.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.focus.forEach { AssistChip(onClick = {}, label = { Text(it.name) }) }
                }
            }

            if (app.notes.isNotBlank()) {
                SectionLabel("Notes")
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(app.notes, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }

    editing?.let { round ->
        val index = state.rounds.indexOfFirst { it.id == round.id }
        RoundSheet(
            round = state.rounds.getOrNull(index) ?: round,
            isFirst = index <= 0,
            isLast = index == state.rounds.lastIndex,
            onSave = viewModel::saveRound,
            onMove = { delta -> viewModel.moveRound(round, delta) },
            onDelete = { viewModel.deleteRound(round) },
            onDismiss = { editing = null },
        )
    }

    if (confirmDelete && app != null) {
        ConfirmDialog(
            title = "Delete application?",
            text = "${app.company}, all its rounds and their reminders will be removed.",
            onConfirm = { viewModel.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ReadinessCard(readiness: Readiness) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val percent = readiness.percent
            Text(
                if (percent == null) "Readiness: nothing to rate yet" else "Readiness: $percent%",
                style = MaterialTheme.typography.titleMedium,
            )
            if (percent != null) {
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                Text(
                    "${readiness.items} item(s) in focus subjects · ${readiness.weak} weak",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (readiness.emptySubjects.isNotEmpty()) {
                Text(
                    "Nothing yet for: ${readiness.emptySubjects.joinToString()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun RoundRow(round: Round, isCurrent: Boolean, now: Long, onClick: () -> Unit, onResult: (Boolean) -> Unit) {
    val pending = round.isResultPending(now)
    val (icon, tint) = roundIcon(round, pending)
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint())
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        round.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isCurrent) FontWeight.Bold else null,
                    )
                    Text(
                        roundStateText(round, now) ?: "Not scheduled",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (pending) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (round.notes.isNotBlank()) {
                        Text(round.notes, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
                if (isCurrent) Text("Current", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (isCurrent) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onResult(false) }, modifier = Modifier.weight(1f)) { Text("Not cleared") }
                    Button(onClick = { onResult(true) }, modifier = Modifier.weight(1f)) { Text("Cleared") }
                }
            }
        }
    }
}

private fun roundIcon(round: Round, pending: Boolean): Pair<ImageVector, @Composable () -> androidx.compose.ui.graphics.Color> = when {
    pending -> Icons.Filled.HourglassTop to { MaterialTheme.colorScheme.tertiary }
    round.status == RoundStatus.CLEARED -> Icons.Filled.CheckCircle to { MaterialTheme.colorScheme.primary }
    round.status == RoundStatus.NOT_CLEARED -> Icons.Filled.Cancel to { MaterialTheme.colorScheme.error }
    round.status == RoundStatus.SKIPPED -> Icons.Filled.SkipNext to { MaterialTheme.colorScheme.onSurfaceVariant }
    round.status == RoundStatus.SCHEDULED -> Icons.Filled.Event to { MaterialTheme.colorScheme.primary }
    else -> Icons.Filled.RadioButtonUnchecked to { MaterialTheme.colorScheme.onSurfaceVariant }
}
