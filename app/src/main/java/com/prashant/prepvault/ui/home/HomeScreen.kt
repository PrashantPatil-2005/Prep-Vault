package com.prashant.prepvault.ui.home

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.ProfileRules
import com.prashant.prepvault.data.RoundWithCompany
import com.prashant.prepvault.data.SubjectWithCounts
import com.prashant.prepvault.data.WeakSpots
import com.prashant.prepvault.ui.components.AccentProgress
import com.prashant.prepvault.ui.components.HeroCard
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.Tag
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatCountdown
import com.prashant.prepvault.ui.components.formatDateTime
import com.prashant.prepvault.ui.theme.Accent
import com.prashant.prepvault.ui.theme.HeroGradient
import com.prashant.prepvault.ui.theme.OnHero
import com.prashant.prepvault.ui.theme.colors
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onReviseApplication: (Long) -> Unit,
    onOpenApplication: (Long) -> Unit,
    onReviseDue: () -> Unit,
    onOpenDsaDue: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onOpenSubject: (Long) -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onReviseWeak: () -> Unit,
    onOpenDsa: () -> Unit,
) {
    val viewModel = appViewModel { HomeViewModel(it.container.repository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val app = LocalContext.current.applicationContext as PrepVaultApp
    val profile by app.container.profileStore.profile.collectAsStateWithLifecycle()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        profile?.let { "Hi, ${ProfileRules.firstName(it.name)}" } ?: "PrepVault",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    val details = listOfNotNull(
                        profile?.targetRole?.takeIf { it.isNotBlank() },
                        profile?.goalDate?.let { ProfileRules.goalText(it, now) },
                    ).joinToString(" · ")
                    if (details.isNotEmpty()) {
                        Text(
                            details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = "Search") }
                IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
            }
        }
        item {
            // Only rounds still ahead get a countdown; past scheduled rounds are "result pending".
            val next = state.scheduledRounds.firstOrNull { (it.dateTime ?: 0) >= now }
            val pending = state.scheduledRounds.firstOrNull { (it.dateTime ?: 0) < now }
            when {
                next != null -> NextRoundCard(
                    next, now,
                    onRevise = { onReviseApplication(next.applicationId) },
                    onOpen = { onOpenApplication(next.applicationId) },
                )
                pending != null -> OutlinedCard(Modifier.fillMaxWidth().clickable { onOpenApplication(pending.applicationId) }) {
                    Text(
                        "Result pending: ${pending.company} ${pending.name}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Accent.AMBER.colors.color,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                !state.loading -> OutlinedCard(Modifier.fillMaxWidth()) {
                    Text(
                        "No scheduled rounds. Add an application in the Interviews tab and set a round's date to get a countdown and reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DueTile("Topics due", state.dueTopics, Accent.INDIGO, Modifier.weight(1f), onReviseDue)
                DueTile("Problems due", state.dueProblems, Accent.TEAL, Modifier.weight(1f), onOpenDsaDue)
            }
        }
        if (!state.loading) {
            item {
                val streak = Accent.ORANGE.colors
                Card(
                    colors = CardDefaults.cardColors(containerColor = streak.container, contentColor = streak.onContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (state.streakDays == 0 && state.reviewsThisWeek == 0) {
                            "Revise a card to start a streak."
                        } else {
                            "Streak: ${state.streakDays} day(s) · ${state.reviewsThisWeek} review(s) in the last 7 days"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
        state.oneLiner?.let { line ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenTopic(line.topic.id) },
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Today's one-liner · ${line.subjectName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Text(line.topic.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(line.topic.oneLiner, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }
        if (state.weak.isNotEmpty()) {
            item { WeakSpotsCard(state.weak, onReviseWeak, onOpenTopic, onOpenDsaDue = onOpenDsa) }
        }
        item { SectionLabel("Progress (topics done)", Modifier.padding(top = 4.dp)) }
        val withTopics = state.subjects.filter { it.topicCount > 0 }
        if (withTopics.isEmpty() && !state.loading) {
            item {
                Text(
                    "Add topics in the Library to see progress per subject.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(withTopics, key = { it.id }) { SubjectProgress(it, onClick = { onOpenSubject(it.id) }) }
    }
}

@Composable
private fun WeakSpotsCard(
    items: List<WeakSpots.Item>,
    onRevise: () -> Unit,
    onOpenTopic: (Long) -> Unit,
    onOpenDsaDue: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Weak spots (${items.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Accent.RED.colors.color,
            )
            items.take(5).forEach { item ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { if (item.isProblem) onOpenDsaDue() else onOpenTopic(item.id) }
                        .padding(vertical = 6.dp),
                ) {
                    Text(item.title, modifier = Modifier.weight(1f), maxLines = 1)
                    Tag(
                        "${if (item.isProblem) "DSA" else "Topic"} · ${item.confidence}/5",
                        Accent.forConfidence(item.confidence),
                    )
                }
            }
            Button(onClick = onRevise, modifier = Modifier.padding(top = 4.dp)) { Text("Revise weak spots") }
        }
    }
}

@Composable
private fun NextRoundCard(round: RoundWithCompany, now: Long, onRevise: () -> Unit, onOpen: () -> Unit) {
    val at = round.dateTime ?: return
    HeroCard(onClick = onOpen) {
        Text("Next round", style = MaterialTheme.typography.labelLarge)
        Text("${round.company} · ${round.name}", style = MaterialTheme.typography.titleLarge)
        Text(formatCountdown(at, now), style = MaterialTheme.typography.displaySmall)
        Text(formatDateTime(at), style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = onRevise,
            colors = ButtonDefaults.buttonColors(containerColor = OnHero, contentColor = HeroGradient.first()),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Revise")
        }
    }
}

@Composable
private fun DueTile(label: String, count: Int, accent: Accent, modifier: Modifier, onClick: () -> Unit) {
    val colors = accent.colors
    Card(
        colors = CardDefaults.cardColors(containerColor = colors.container, contentColor = colors.onContainer),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(count.toString(), style = MaterialTheme.typography.headlineLarge)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SubjectProgress(subject: SubjectWithCounts, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp)) {
        Row {
            Text(subject.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                "${subject.doneCount}/${subject.topicCount}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AccentProgress(
            progress = subject.doneCount.toFloat() / subject.topicCount,
            accent = Accent.forId(subject.id),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
