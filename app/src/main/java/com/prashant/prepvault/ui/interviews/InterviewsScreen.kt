package com.prashant.prepvault.ui.interviews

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.Interview
import com.prashant.prepvault.data.InterviewStatus
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatCountdown
import com.prashant.prepvault.ui.components.formatDateTime
import com.prashant.prepvault.ui.components.interviewStatusLabel

@Composable
fun InterviewsScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val viewModel = appViewModel { InterviewsViewModel(it.container.repository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Add interview") }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                "Interviews",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
            )
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Upcoming (${state.upcoming.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Past (${state.past.size})") })
            }
            val list = if (tab == 0) state.upcoming else state.past
            when {
                state.loading -> Unit
                list.isEmpty() -> EmptyState(
                    if (tab == 0) "No upcoming interviews.\nTap + to add one." else "No past interviews yet."
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(list, key = { it.id }) { interview ->
                        InterviewRow(interview, showCountdown = tab == 0, onClick = { onOpen(interview.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun InterviewRow(interview: Interview, showCountdown: Boolean, onClick: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(interview.company, style = MaterialTheme.typography.titleMedium)
                val role = listOf(interview.role, interview.round).filter { it.isNotBlank() }.joinToString(" · ")
                if (role.isNotEmpty()) {
                    Text(role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    formatDateTime(interview.dateTime),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Text(
                if (showCountdown) formatCountdown(interview.dateTime) else interviewStatusLabel(interview.status),
                style = MaterialTheme.typography.labelLarge,
                color = when (interview.status) {
                    InterviewStatus.SELECTED -> MaterialTheme.colorScheme.primary
                    InterviewStatus.REJECTED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.tertiary
                },
            )
        }
    }
}
