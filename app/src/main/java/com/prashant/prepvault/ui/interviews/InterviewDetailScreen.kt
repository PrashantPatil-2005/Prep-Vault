package com.prashant.prepvault.ui.interviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.InterviewStatus
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatCountdown
import com.prashant.prepvault.ui.components.formatDateTime
import com.prashant.prepvault.ui.components.interviewStatusLabel
import com.prashant.prepvault.ui.components.openLink
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InterviewDetailScreen(
    interviewId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onRevise: (Long) -> Unit,
) {
    val viewModel = appViewModel("interview-$interviewId") { InterviewDetailViewModel(it.container, interviewId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    val interview = state.interview

    // Tick every 30 s so the countdown stays current.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Interview") },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    if (interview != null) {
                        IconButton(onClick = { onEdit(interview.id) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                },
            )
        },
    ) { padding ->
        if (state.loading) return@Scaffold
        if (interview == null) {
            EmptyState("This interview no longer exists.", Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(interview.company, style = MaterialTheme.typography.headlineSmall)
                val role = listOf(interview.role, interview.round).filter { it.isNotBlank() }.joinToString(" · ")
                if (role.isNotEmpty()) {
                    Text(role, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        formatCountdown(interview.dateTime, now),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        formatDateTime(interview.dateTime),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Button(onClick = { onRevise(interview.id) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Bolt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Revise for this")
            }
            if (interview.jdLink.isNotBlank()) {
                OutlinedButton(onClick = { openLink(context, interview.jdLink) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Open JD")
                }
            }

            SectionLabel("Status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    InterviewStatus.UPCOMING, InterviewStatus.DONE, InterviewStatus.SELECTED, InterviewStatus.REJECTED,
                ).forEach { s ->
                    FilterChip(
                        selected = interview.status == s,
                        onClick = { viewModel.setStatus(s) },
                        label = { Text(interviewStatusLabel(s)) },
                    )
                }
            }

            SectionLabel("Focus subjects")
            if (state.focus.isEmpty()) {
                Text(
                    "None picked. Edit the interview to choose what to revise.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.focus.forEach { AssistChip(onClick = {}, label = { Text(it.name) }) }
                }
            }

            if (interview.notes.isNotBlank()) {
                SectionLabel("Notes")
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(interview.notes, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }

    if (confirmDelete && interview != null) {
        ConfirmDialog(
            title = "Delete interview?",
            text = "${interview.company} and its reminders will be removed.",
            onConfirm = { viewModel.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
}
